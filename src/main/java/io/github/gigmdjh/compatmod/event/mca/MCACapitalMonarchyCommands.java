package io.github.gigmdjh.compatmod.event.mca;

import com.mojang.brigadier.arguments.StringArgumentType;
import io.github.gigmdjh.compatmod.CompatMod;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.UUID;

/**
 * MCA Capitals의 /capitalfounding 명령에 군주제 거부 취소 기능을 추가한다.
 * CompatMod에서 NeoForge 게임 이벤트 버스에 직접 등록한다.
 */
public final class MCACapitalMonarchyCommands {
    private static final String MCA_CAPITALS_ID = "mcacapitals";
    private static final String CAPITAL_MANAGER =
            "com.majesttyx.mcacapitals.capital.CapitalManager";
    private static final String CAPITAL_RECORD =
            "com.majesttyx.mcacapitals.capital.CapitalRecord";
    private static final String CAPITAL_DATA_ACCESS =
            "com.majesttyx.mcacapitals.data.CapitalDataAccess";
    private static final String CAPITAL_CHRONICLE_SERVICE =
            "com.majesttyx.mcacapitals.capital.CapitalChronicleService";

    private static final String[] VILLAGE_MANAGERS = {
            "net.mca.server.world.data.VillageManager",
            "forge.net.mca.server.world.data.VillageManager",
            "fabric.net.mca.server.world.data.VillageManager",
            "quilt.net.mca.server.world.data.VillageManager"
    };

    private MCACapitalMonarchyCommands() {
    }

    public static void onRegisterCommands(RegisterCommandsEvent event) {
        if (!ModList.get().isLoaded(MCA_CAPITALS_ID)) {
            return;
        }

        // Brigadier merges nodes with the same literal, preserving MCA's existing subcommands.
        // Match MCA's existing command permissions; its claimself/appoint/reject commands
        // do not require OP level 2.
        event.getDispatcher().register(
                Commands.literal("capitalfounding")
                        .then(Commands.literal("unreject")
                                .executes(context -> cancelRejection(context.getSource(), null))
                                .then(Commands.argument("capitalId", StringArgumentType.word())
                                        .executes(context -> cancelRejection(
                                                context.getSource(),
                                                StringArgumentType.getString(context, "capitalId")
                                        ))
                                )
                        )
        );
        CompatMod.LOGGER.info("[{}] MCA Capitals /capitalfounding unreject 명령 등록 완료", CompatMod.MOD_ID);
    }

    private static int cancelRejection(CommandSourceStack source, String rawCapitalId) {
        if (!ModList.get().isLoaded(MCA_CAPITALS_ID)) {
            return fail(source, "MCA Capitals가 설치되어 있지 않습니다.");
        }

        ServerLevel level = source.getLevel();
        Object capital;
        String villageName = null;

        if (rawCapitalId != null) {
            UUID capitalId;
            try {
                capitalId = UUID.fromString(rawCapitalId);
            } catch (IllegalArgumentException exception) {
                return fail(source, "올바른 Capital UUID를 입력하세요.");
            }

            capital = getCapitalById(capitalId);
            if (capital == null) {
                return fail(source, "해당 UUID의 MCA Capital을 찾을 수 없습니다.");
            }

            Integer villageId = asInteger(invoke(capital, "getVillageId"));
            VillageInfo village = villageId == null ? null : findVillageById(level, villageId);
            if (village != null) {
                villageName = village.name();
            }
            if (villageName == null || villageName.isBlank()) {
                villageName = "Capital " + capitalId;
            }
        } else {
            if (!(source.getEntity() instanceof ServerPlayer player)) {
                return fail(source, "플레이어는 MCA 마을 안에서 실행하거나 Capital UUID를 지정해야 합니다.");
            }

            VillageInfo village = findVillageForPlayer(level, player.getUUID());
            if (village == null) {
                return fail(source, "현재 플레이어가 속한 MCA 마을을 찾을 수 없습니다. Capital UUID를 지정해 보세요.");
            }

            capital = getCapitalByVillageId(village.id());
            villageName = village.name();
            if (capital == null) {
                return fail(source, "현재 MCA 마을은 아직 MCA Capital이 아닙니다.");
            }
        }

        Object rejectedValue = invoke(capital, "isMonarchyRejected");
        if (!(rejectedValue instanceof Boolean rejected)) {
            CompatMod.LOGGER.warn("[{}] MCA Capitals API에서 isMonarchyRejected()를 읽지 못했습니다.",
                    CompatMod.MOD_ID);
            return fail(source, "현재 MCA Capitals 버전의 군주제 상태를 읽을 수 없습니다.");
        }
        if (!rejected) {
            return fail(source, "이 수도는 이미 군주제를 거부한 상태가 아닙니다.");
        }

        try {
            capital.getClass().getMethod("setMonarchyRejected", boolean.class).invoke(capital, false);
            addChronicleEntry(level, capital, villageName);
            markCapitalDataDirty(level);
        } catch (ReflectiveOperationException | LinkageError exception) {
            // 저장에 실패하면 실행 중인 메모리 상태도 원래 값으로 되돌린다.
            try {
                capital.getClass().getMethod("setMonarchyRejected", boolean.class).invoke(capital, true);
                markCapitalDataDirty(level);
            } catch (ReflectiveOperationException | LinkageError rollbackException) {
                exception.addSuppressed(rollbackException);
            }
            CompatMod.LOGGER.error("[{}] MCA Capital 군주제 거부 취소에 실패했습니다.",
                    CompatMod.MOD_ID, exception);
            return fail(source, "군주제 거부를 취소하거나 저장하지 못했습니다. 로그를 확인하세요.");
        }

        final String resolvedVillageName =
                villageName == null || villageName.isBlank() ? "해당 수도" : villageName;
        source.sendSuccess(
                () -> Component.literal(
                        "'" + resolvedVillageName + "'의 군주제 거부를 취소했습니다. "
                                + "MCA Capitals의 다음 정기 검사에서 조건이 충족되면 왕실 두루마리가 다시 발급됩니다."
                ),
                false
        );
        return 1;
    }

    private static Object getCapitalById(UUID capitalId) {
        try {
            Class<?> manager = Class.forName(CAPITAL_MANAGER);
            return manager.getMethod("getCapital", UUID.class).invoke(null, capitalId);
        } catch (ReflectiveOperationException | LinkageError exception) {
            CompatMod.LOGGER.warn("[{}] MCA Capital을 UUID로 조회하지 못했습니다.", CompatMod.MOD_ID, exception);
            return null;
        }
    }

    private static Object getCapitalByVillageId(Integer villageId) {
        try {
            Class<?> manager = Class.forName(CAPITAL_MANAGER);
            return manager.getMethod("getCapitalByVillageId", Integer.class).invoke(null, villageId);
        } catch (ReflectiveOperationException | LinkageError exception) {
            CompatMod.LOGGER.warn("[{}] MCA Capital을 마을 ID로 조회하지 못했습니다.", CompatMod.MOD_ID, exception);
            return null;
        }
    }

    private static VillageInfo findVillageForPlayer(ServerLevel level, UUID playerId) {
        for (String className : VILLAGE_MANAGERS) {
            try {
                Class<?> managerClass = Class.forName(className);
                Object manager = managerClass.getMethod("get", ServerLevel.class).invoke(null, level);
                if (!(manager instanceof Iterable<?> villages)) {
                    continue;
                }

                for (Object village : villages) {
                    Object residents = invoke(village, "getResidentsUUIDs");
                    if (residents instanceof Collection<?> collection && collection.contains(playerId)) {
                        Integer id = asInteger(invoke(village, "getId"));
                        if (id != null) {
                            return new VillageInfo(id, asString(invoke(village, "getName")));
                        }
                    }
                }
            } catch (ReflectiveOperationException | LinkageError ignored) {
            }
        }
        return null;
    }

    private static VillageInfo findVillageById(ServerLevel level, Integer villageId) {
        for (String className : VILLAGE_MANAGERS) {
            try {
                Class<?> managerClass = Class.forName(className);
                Object manager = managerClass.getMethod("get", ServerLevel.class).invoke(null, level);
                if (!(manager instanceof Iterable<?> villages)) {
                    continue;
                }

                for (Object village : villages) {
                    Integer id = asInteger(invoke(village, "getId"));
                    if (villageId.equals(id)) {
                        return new VillageInfo(id, asString(invoke(village, "getName")));
                    }
                }
            } catch (ReflectiveOperationException | LinkageError ignored) {
            }
        }
        return null;
    }

    private static void addChronicleEntry(ServerLevel level, Object capital, String villageName) {
        try {
            Class<?> service = Class.forName(CAPITAL_CHRONICLE_SERVICE);
            Class<?> record = Class.forName(CAPITAL_RECORD);
            String entry = "The people of " + villageName + " withdrew their rejection of monarchy.";
            service.getMethod("addEntry", ServerLevel.class, record, String.class)
                    .invoke(null, level, capital, entry);
        } catch (ReflectiveOperationException | LinkageError exception) {
            CompatMod.LOGGER.debug("[{}] MCA Capital 연대기 기록을 건너뜁니다.",
                    CompatMod.MOD_ID, exception);
        }
    }

    private static void markCapitalDataDirty(ServerLevel level) throws ReflectiveOperationException {
        Class<?> dataAccess = Class.forName(CAPITAL_DATA_ACCESS);
        Method markDirty = dataAccess.getMethod("markDirty", ServerLevel.class);
        markDirty.invoke(null, level);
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

    private static Integer asInteger(Object value) {
        return value instanceof Number number ? number.intValue() : null;
    }

    private static String asString(Object value) {
        return value instanceof String string ? string : null;
    }

    private static int fail(CommandSourceStack source, String message) {
        source.sendFailure(Component.literal(message));
        return 0;
    }

    private record VillageInfo(Integer id, String name) {
    }
}
