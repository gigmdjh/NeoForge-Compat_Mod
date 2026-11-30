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
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 모드팩 기본 키 배치를 게임 인스턴스마다 항목별 최초 1회 적용한다.
 *
 * <p>실제 키 설정은 Minecraft의 {@code options.txt}에 저장한다. 첫 클라이언트 틱에
 * 해당 키가 모드 원래 기본값 그대로일 때만 새 키로 바꾸며, 사용자가 직접 변경한 키는 건드리지 않는다.
 *
 * <p>처리한 항목 ID는 모드 버전과 무관한 {@code config/compatmod-key-migrations.txt}에 저장한다.
 * 따라서 모드를 업데이트해도 이미 처리한 키는 다시 변경되지 않는다. 새 마이그레이션을 추가할 때는
 * 새로운 ID를 부여하고 기존 ID를 버전별로 바꾸지 않는다. 대상 모드가 없으면 처리 기록을 남기지 않아
 * 나중에 설치되었을 때 적용할 수 있다.
 */
@EventBusSubscriber(modid = CompatMod.MOD_ID, value = Dist.CLIENT)
public final class KeyDefaults {
    /** @param id 버전과 무관하게 유지할 처리 ID, @param oldKey 모드 원래 기본 키, @param newKey 바꿀 키 */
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
        } catch (IOException e) {
            // 기록을 읽지 못하면 추측으로 덮어쓰지 않고 이번 실행에서는 키 변경을 중단한다.
            CompatMod.LOGGER.warn("[{}] 키 마이그레이션 기록을 처리하지 못했습니다. 기존 키 설정은 유지합니다.",
                    CompatMod.MOD_ID, e);
        } catch (Throwable t) {
            CompatMod.LOGGER.warn("[{}] 기본 키 배치 적용에 실패했습니다", CompatMod.MOD_ID, t);
        }
    }

    private static void apply(Minecraft mc) throws IOException {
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
            // 기본값이 그대로인 경우에만 자동 변경한다. 사용자 지정 키는 그대로 둔다.
            if (mapping.isDefault() && mapping.getKey().getName().equals(entry.oldKey())) {
                mapping.setKey(InputConstants.getKey(entry.newKey()));
                keysChanged = true;
                CompatMod.LOGGER.info("[{}] 키 배치 적용: {} {} -> {}",
                        CompatMod.MOD_ID, entry.mapping(), entry.oldKey(), entry.newKey());
            }
            // 사용자가 이미 바꿨거나 기본값이 다른 경우도 처리 완료로 기록해 이후 업데이트에서 덮어쓰지 않는다.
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

    private static Set<String> readMarker(Path file) throws IOException {
        Set<String> ids = new LinkedHashSet<>();
        if (Files.exists(file)) {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String id = line.trim();
                if (!id.isEmpty() && !id.startsWith("#")) {
                    ids.add(id);
                }
            }
        }
        return ids;
    }

    private static void writeMarker(Path file, Set<String> ids) throws IOException {
        Path parent = file.getParent();
        Files.createDirectories(parent);
        StringBuilder text = new StringBuilder(
                "# Stable migration IDs. Keep this file when updating compatmod; do not version or reset it.\n");
        for (String id : ids) {
            text.append(id).append('\n');
        }

        Path temp = Files.createTempFile(parent, "compatmod-key-migrations-", ".tmp");
        try {
            Files.writeString(temp, text.toString(), StandardCharsets.UTF_8);
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
