package io.github.gigmdjh.compatmod.mixin;

import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * 대상 모드가 설치된 경우에만 믹스인을 적용한다.
 * 믹스인 클래스가 속한 하위 패키지에 따라 필요한 모드가 정해진다.
 *
 * <ul>
 *   <li>{@code chromeware.*}: Chromeware 필요</li>
 *   <li>{@code chromeware.thirst.*}: Chromeware + Legendary Survival Overhaul 필요</li>
 *   <li>{@code iris.*}: Iris + Chromeware 필요</li>
 *   <li>{@code cinecreate.*}: Chromeware + Cinematic Interactions: Create 필요</li>
 *   <li>{@code mca.factory.*}: MCA + Create 필요</li>
 *   <li>{@code mca.*}: MCA + Chromeware 필요</li>
 * </ul>
 */
public class CompatMixinPlugin implements IMixinConfigPlugin {
    private static final String PREFIX = "io.github.gigmdjh.compatmod.mixin.";

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        String rest = mixinClassName.startsWith(PREFIX) ? mixinClassName.substring(PREFIX.length()) : mixinClassName;
        if (rest.startsWith("chromeware.thirst.")) {
            return present("chromeware") && present("legendarysurvivaloverhaul");
        }
        if (rest.startsWith("mca.factory.")) {
            return present("mca") && present("create");
        }
        if (rest.startsWith("mca.")) {
            return present("mca") && present("chromeware");
        }
        if (rest.startsWith("chromeware.")) {
            return present("chromeware");
        }
        if (rest.startsWith("iris.")) {
            return present("iris") && present("chromeware");
        }
        if (rest.startsWith("cinecreate.")) {
            return present("chromeware") && present("cinecreate");
        }
        return true;
    }

    private static boolean present(String modId) {
        LoadingModList list = LoadingModList.get();
        return list != null && list.getModFileById(modId) != null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
