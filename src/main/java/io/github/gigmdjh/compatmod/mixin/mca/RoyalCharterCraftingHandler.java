package io.github.gigmdjh.compatmod.mixin.mca;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Comparator;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = "compatmod")
public final class RoyalCharterCraftingHandler {
    private static final String CHARTER_ID = "mcacapitals:royal_charter";
    private static final String[] VILLAGE_MANAGERS = {
            "net.mca.server.world.data.VillageManager",
            "forge.net.mca.server.world.data.VillageManager",
            "fabric.net.mca.server.world.data.VillageManager",
            "quilt.net.mca.server.world.data.VillageManager"
    };

    private RoyalCharterCraftingHandler() {
    }

    @SubscribeEvent
    public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (!ModList.get().isLoaded("mcacapitals") || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        ItemStack stack = event.getCrafting();
        if (!net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(CHARTER_ID)) {
            return;
        }

        ServerLevel level = player.serverLevel();
        Object village = findVillageForPlayer(level, player.getUUID());
        if (village == null) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    "왕실 두루마리를 제작하려면 MCA 마을 안에 있어야 합니다."));
            return;
        }

        Integer villageId = invokeInt(village, "getId");
        if (villageId == null) {
            return;
        }

        String villageName = invokeString(village, "getName");
        if (villageName == null || villageName.isBlank()) {
            villageName = "Unknown Village";
        }

        UUID capitalId = findCapitalId(villageId);
        if (capitalId == null) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    "이 마을에 연결된 수도 기록이 없어 두루마리의 대상을 지정하지 못했습니다."));
            return;
        }

        final String resolvedVillageName = villageName;
        final UUID resolvedCapitalId = capitalId;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putString("CapitalId", resolvedCapitalId.toString());
            tag.putInt("VillageId", villageId);
            tag.putString("VillageName", resolvedVillageName);
            ListTag candidates = buildCandidates(level, village);
            tag.put("Candidates", candidates);
        });

        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "왕실 두루마리의 대상이 마을 '" + villageName + "'로 지정되었습니다."));
    }

    private static Object findVillageForPlayer(ServerLevel level, UUID playerId) {
        for (String className : VILLAGE_MANAGERS) {
            try {
                Class<?> managerClass = Class.forName(className);
                Method get = managerClass.getMethod("get", ServerLevel.class);
                Object manager = get.invoke(null, level);
                if (!(manager instanceof Iterable<?> villages)) {
                    continue;
                }
                for (Object village : villages) {
                    Object residents = invoke(village, "getResidentsUUIDs");
                    if (residents instanceof Collection<?> collection && collection.contains(playerId)) {
                        return village;
                    }
                }
            } catch (ReflectiveOperationException | LinkageError ignored) {
            }
        }
        return null;
    }

    private static UUID findCapitalId(int villageId) {
        try {
            Class<?> manager = Class.forName("com.majesttyx.mcacapitals.capital.CapitalManager");
            Object capital = manager.getMethod("getCapitalByVillageId", Integer.class).invoke(null, villageId);
            if (capital == null) {
                return null;
            }
            Object id = capital.getClass().getMethod("getCapitalId").invoke(capital);
            return id instanceof UUID uuid ? uuid : null;
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    private static ListTag buildCandidates(ServerLevel level, Object village) {
        ListTag candidates = new ListTag();
        Object residents = invoke(village, "getResidentsUUIDs");
        if (!(residents instanceof Collection<?> collection)) {
            return candidates;
        }

        collection.stream()
                .filter(UUID.class::isInstance)
                .map(UUID.class::cast)
                .sorted(Comparator.comparing(UUID::toString))
                .forEach(id -> {
                    Entity entity = level.getEntity(id);
                    if (entity == null || !entity.isAlive() || entity.isRemoved()) {
                        return;
                    }
                    CompoundTag candidate = new CompoundTag();
                    candidate.putString("VillagerId", id.toString());
                    candidate.putString("VillagerName", entity.getName().getString());
                    candidates.add(candidate);
                });
        return candidates;
    }

    private static Object invoke(Object target, String methodName) {
        if (target == null) {
            return null;
        }
        try {
            return target.getClass().getMethod(methodName).invoke(target);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    private static Integer invokeInt(Object target, String methodName) {
        Object value = invoke(target, methodName);
        return value instanceof Integer number ? number : null;
    }

    private static String invokeString(Object target, String methodName) {
        Object value = invoke(target, methodName);
        return value instanceof String string ? string : null;
    }
}
