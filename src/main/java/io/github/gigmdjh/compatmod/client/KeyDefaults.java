package io.github.gigmdjh.compatmod.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.gigmdjh.compatmod.CompatMod;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 모드팩 기본 키 배치를 플레이어마다 최초 1회 적용한다.
 *
 * <p>키 설정은 각 플레이어의 {@code options.txt}에 저장되므로 모드를 설치하는 것만으로는 바뀌지 않는다.
 * 그래서 첫 클라이언트 틱에 아래 목록을 확인해서, 해당 키가 <b>아직 모드 원래 기본값 그대로</b>일 때만
 * 새 키로 바꾼다. 플레이어가 직접 바꿔둔 키는 건드리지 않는다.
 *
 * <p>항목마다 처리 여부를 {@code config/compatmod-key-migrations.txt}에 기록해서, 한 번 처리한 뒤에는
 * 플레이어가 키를 다시 바꿔도 되돌리지 않는다. 대상 모드가 아직 없으면 기록하지 않고 다음 실행 때 다시 본다.
 * 다시 적용하고 싶으면 이 파일을 지우면 된다.
 */
@EventBusSubscriber(modid = CompatMod.MOD_ID, value = Dist.CLIENT)
public final class KeyDefaults {
    /** @param id 처리 기록에 쓰는 이름, @param oldKey 모드 원래 기본 키, @param newKey 바꿀 키 */
    private record Entry(String id, String mapping, String oldKey, String newKey) {
    }

    private static final List<Entry> ENTRIES = List.of(
            // Chromeware 능력 휠: V -> C (V는 줌, 쌍안경 등 다른 모드와 많이 겹침)
            new Entry("chromeware_wheel_c", "key.chromeware.cyberware",
                    "key.keyboard.v", "key.keyboard.c"),
            // Let It Walk 상승: X -> B (X는 Chromeware 운영체제와 겹침, B 메뉴는 조종 중 차단됨)
            new Entry("let_it_walk_raise_b", "key.let_it_walk.raise",
                    "key.keyboard.x", "key.keyboard.b"),
            // Legendary Survival Overhaul 신체 상태: H -> Home (장신구 화면과 겹침)
            new Entry("lso_body_health_home", "key.legendarysurvivaloverhaul.body_health",
                    "key.keyboard.h", "key.keyboard.home")
    );

    private static boolean done;

    private KeyDefaults() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Pre event) {
        if (done) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.options == null) {
            return;
        }
        done = true;
        try {
            apply(mc);
        } catch (Throwable t) {
            CompatMod.LOGGER.warn("[{}] 기본 키 배치 적용에 실패했습니다", CompatMod.MOD_ID, t);
        }
    }

    private static void apply(Minecraft mc) {
        Path marker = FMLPaths.CONFIGDIR.get().resolve("compatmod-key-migrations.txt");
        Set<String> handled = readMarker(marker);
        boolean markerChanged = false;
        boolean keysChanged = false;

        for (Entry entry : ENTRIES) {
            if (handled.contains(entry.id())) {
                continue;
            }
            KeyMapping mapping = find(mc, entry.mapping());
            if (mapping == null) {
                continue; // 대상 모드가 없음: 나중에 설치되면 다시 확인
            }
            if (mapping.isDefault() && mapping.getKey().getName().equals(entry.oldKey())) {
                mapping.setKey(InputConstants.getKey(entry.newKey()));
                keysChanged = true;
                CompatMod.LOGGER.info("[{}] 키 배치 적용: {} {} -> {}",
                        CompatMod.MOD_ID, entry.mapping(), entry.oldKey(), entry.newKey());
            }
            handled.add(entry.id());
            markerChanged = true;
        }

        if (keysChanged) {
            KeyMapping.resetMapping();
            mc.options.save();
        }
        if (markerChanged) {
            writeMarker(marker, handled);
        }
    }

    private static KeyMapping find(Minecraft mc, String name) {
        for (KeyMapping mapping : mc.options.keyMappings) {
            if (mapping.getName().equals(name)) {
                return mapping;
            }
        }
        return null;
    }

    private static Set<String> readMarker(Path file) {
        Set<String> ids = new LinkedHashSet<>();
        try {
            if (Files.exists(file)) {
                for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    String id = line.trim();
                    if (!id.isEmpty() && !id.startsWith("#")) {
                        ids.add(id);
                    }
                }
            }
        } catch (IOException e) {
            CompatMod.LOGGER.warn("[{}] 키 배치 기록을 읽지 못했습니다: {}", CompatMod.MOD_ID, e.toString());
        }
        return ids;
    }

    private static void writeMarker(Path file, Set<String> ids) {
        try {
            StringBuilder text = new StringBuilder("# compatmod가 이미 처리한 기본 키 배치 항목. 지우면 다음 실행 때 다시 적용합니다.\n");
            for (String id : ids) {
                text.append(id).append('\n');
            }
            Files.writeString(file, text.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            CompatMod.LOGGER.warn("[{}] 키 배치 기록을 저장하지 못했습니다: {}", CompatMod.MOD_ID, e.toString());
        }
    }
}
