package net.fodoth.skina.goldentweaks.mixin;

import net.fodoth.skina.goldentweaks.compat.carryon.CarryOnAeroCompatASM;
import net.fodoth.skina.goldentweaks.compat.cataclysm.CataclysmParticleCompatASM;
import net.fodoth.skina.goldentweaks.compat.cqa.CqaClientIconASM;
import net.fodoth.skina.goldentweaks.compat.ae2autopatternupload.Ae2ApuASM;
import net.fodoth.skina.goldentweaks.compat.appliedkjs.AppliedKjsASM;
import net.fodoth.skina.goldentweaks.compat.exspectriments.ExspectrimentsASM;
import net.fodoth.skina.goldentweaks.compat.ftbquests.FTBQuestsLangSplitterASM;
import net.fodoth.skina.goldentweaks.compat.linearbearing.LinearbearingASM;
import net.fodoth.skina.goldentweaks.compat.ldlib2.Ldlib2ASM;
import net.fodoth.skina.goldentweaks.compat.citresewn.CITLazyCacheASM;
import net.fodoth.skina.goldentweaks.compat.acceleratedrendering.GTModelCacheASM;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLLoader;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;

import java.util.List;
import java.util.Set;

import static net.fodoth.skina.goldentweaks.util.ModPresent.checkIfPresent;

public class GoldenTweaksMixinPlugin implements IMixinConfigPlugin {

    private static boolean isModLoaded(String modId) {
        return FMLLoader.getLoadingModList().getModFileById(modId) != null;
    }

    /**
     * A mixin class that links a class from an absent mod cannot be resolved by the mixin
     * transformer; the resulting {@code NoClassDefFoundError} is rethrown as a
     * {@code MixinTransformerError} and aborts startup. {@link MixinRequirements} records those
     * per-mixin dependencies so the mixin is skipped instead.
     */
    private static boolean requirementsMet(String mixinClassName) {
        String[] required = MixinRequirements.BY_MIXIN.get(mixinClassName);
        if (required == null) {
            return true;
        }
        for (String modId : required) {
            if (!isModPresent(modId)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isModPresent(String modId) {
        // JEI 的类也可能由 TMRV 这类替代实现提供，不能只看 jei 这个 modId
        if ("jei".equals(modId)) {
            return isModLoaded("jei") || isModLoaded("toomanyrecipeviewers");
        }
        return isModLoaded(modId);
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {

        // 扁平资源索引：目标是原版类，缺了不该发生，但按既有约定仍做一次存在性检查
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.horizon.")) {
            return checkIfPresent(targetClassName);
        }

        if (mixinClassName.contains(".fix.yesstevemodel.")) {
            return FMLEnvironment.dist.isClient() && isModLoaded("yes_steve_model") && checkIfPresent(targetClassName);
        }

        if (mixinClassName.contains(".fix.geckolib.")) {
            return FMLEnvironment.dist.isClient() && isModLoaded("geckolib") && checkIfPresent(targetClassName);
        }

        if (mixinClassName.endsWith("fix.modernfix.IngredientMixin")) {
            return isModLoaded("modernfix");
        }

        if (mixinClassName.endsWith("fix.colorwheel.ClrwlTransformPatcherMixin")) {
            return FMLEnvironment.dist.isClient() && isModLoaded("colorwheel") && isModLoaded("iris")
                    && checkIfPresent(targetClassName);
        }

        if (mixinClassName.endsWith("fix.continuity.ModelWrappingHandlerMixin")) {
            return FMLEnvironment.dist.isClient() && isModLoaded("continuity") && checkIfPresent(targetClassName);
        }

        if (mixinClassName.endsWith("keyframe.bone.BoneKeyFrameProcessorMixin")
                || mixinClassName.endsWith("touhoulittlemaid.client.resource.GeckoModelLoaderMixin")
                || mixinClassName.endsWith("keyframe.bone.EasingTypeMixin")
                || mixinClassName.endsWith("keyframe.BoneAnimationMixin")) {
            return FMLEnvironment.dist.isClient() && isModLoaded("touhou_little_maid");
        }

        if (mixinClassName.endsWith("fix.iris.TransformPatcherMixin")) {
            return FMLEnvironment.dist.isClient() && isModLoaded("iris");
        }
        if (mixinClassName.endsWith("fix.fancymenu.ClientResourceIndexBuilderMixin")) {
            return FMLEnvironment.dist.isClient() && isModLoaded("fancymenu") && checkIfPresent(targetClassName);
        }

        if (mixinClassName.endsWith("fix.acceleratedrendering.SimpleBakedModelMixin")) {
            return FMLEnvironment.dist.isClient() && isModLoaded("acceleratedrendering");
        }

        if (mixinClassName.endsWith("fix.citresewn.ItemStackMixin")) {
            return FMLEnvironment.dist.isClient() && isModLoaded("citresewn")
                    && isModLoaded("citresewn_defaults");
        }

        if (mixinClassName.endsWith("fix.flavorimmerseddailyargo.AutomaticProductDiscoveryMixin")) {
            return isModLoaded("flavor_immersed_daily_argo");
        }

        if (mixinClassName.endsWith("fix.emi.ListEmiIngredientAccessor")
                || mixinClassName.endsWith("fix.emi.ListEmiIngredientMixin")) {
            return isModLoaded("emi");
        }

        if (mixinClassName.endsWith("fix.awi.JeiCompatibilityMixin")) {
            return FMLEnvironment.dist.isClient() && isModLoaded("awi") && isModLoaded("emi")
                    && isModLoaded("toomanyrecipeviewers");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.touhoulittlemaidspell.")) {
            return isModLoaded("touhou_little_maid_spell");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.gravitation.")) {
            return isModLoaded("simulated") && isModLoaded("gravitation");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.createaerofreight.PackingMachineJeiPluginMixin")) {
            return isModLoaded("create_aerofreight") && (isModLoaded("jei") || isModLoaded("toomanyrecipeviewers"));
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.createaerofreight.")) {
            return isModLoaded("create_aerofreight");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.feature.dangomusic.")) {
            return isModLoaded("dangomusic");
        }

        if (!requirementsMet(mixinClassName)) {
            return false;
        }

        // 万法皆通 mixin 写错
        if (mixinClassName.contains("com.github.yimeng261.maidspell.mixin.tlm.MaidFeedOwnerTaskMixin")) {
            return false;
        }

        if (mixinClassName.contains("com.konrados.ramization.mixin.MixinTextureAtlas")) {
            return false;
        }

        if (mixinClassName.contains("io.redspace.ironsjewelry.mixin.VillagerMixin")) {
            return false;
        }

        // traveloptics 4.x 编译期直接引用灾变的 ModParticle.SANDSTORM，
        // 而灾变 3.33 移除了该粒子（注册与字段一并删除），运行时字段解析失败会抛 NoSuchFieldError。
        // 这里给灾变 ModParticle 补回该字段（别名到一个仍存在的粒子）作为兜底。
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.cataclysm")) {
            return isModLoaded("cataclysm") && isModLoaded("traveloptics");
        }

        // 这些 mixin 注入 iron's spellbooks 的召唤物目标逻辑，并引用 alshanex 魔宠 / familiarslib 的类型。
        // 只要 iron 存在这些 mixin 就会尝试应用，缺 familiarslib 时会在应用阶段抛 NoClassDefFoundError，
        // 因此三个依赖必须同时存在。
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.traveloptics")) {
            return isModLoaded("traveloptics")
                    && isModLoaded("irons_spellbooks")
                    && isModLoaded("familiarslib");
        }

        // additional_attributes 的 SpellUtils 覆盖仅在 iron's spellbooks 存在时才有意义
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.irons_spellbooks")) {
            return isModLoaded("irons_spellbooks")
                    && checkIfPresent("de.cadentem.additional_attributes.compat.irons_spellbooks.SpellUtils");
        }

        // alshanex 魔宠相关 mixin 需要 familiarslib，属性桥接还需要 iron's spellbooks 的属性注册表
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.feature.alshanex_familiars")) {
            return isModLoaded("alshanex_familiars")
                    && isModLoaded("familiarslib")
                    && isModLoaded("irons_spellbooks");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.feature.ae_better_villagers")) {
            return isModLoaded("ae2cs") && isModLoaded("neoecoae") && isModLoaded("extendedae") && isModLoaded("ae2helpers") && isModLoaded("packagedauto");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.feature.compactmachines")) {
            return isModLoaded("compactmachines");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.compactmachines")) {
            return isModLoaded("compactmachines");
        }

        // Create 的排液/注液 JEI 页用 ItemHelper.sameItem 判断容器「有没有变化」，而它只比较物品类型、
        // 忽略数据组件：「同一物品 + 流体组件」的容器（mio_icif 单元等）会被判成没变化 ——
        // 排液页于是把注满的容器当成产物，注液页则整条配方被跳过
        if (mixinClassName.endsWith("fix.create.ItemDrainCategorySameItemMixin")
                || mixinClassName.endsWith("fix.create.SpoutCategorySameItemMixin")) {
            return isModLoaded("create");
        }

        // Create 搅拌机（机械搅拌器）自动执行无序合成配方时，DummyCraftingContainer 未提供
        // 宽/高/物品，asCraftInput() 会返回空输入，getRemainingItems 因此丢失合成余留物
        // （例如全矿矿物模组的矿锤会被整把消耗，而不是仅损耗 1 点耐久）
        if (mixinClassName.endsWith("fix.create.BasinRecipeMixin")) {
            return isModLoaded("create");
        }

        // 工作盆里的固体粉末改用单层 powder 遮罩渲染
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.compat.create.")) {
            return isModLoaded("create");
        }

        // Create 6.0.10 连续碰撞：实体包围盒中心与装置碰撞箱中心完全重合（零分离退化）时
        // ContinuousSeparationManifold.axis / normalAxis 保持 null，collideMany 读取时 NPE 崩溃
        if (mixinClassName.endsWith("fix.create.ContinuousSeparationManifoldMixin")) {
            return isModLoaded("create");
        }

        // Create 溜槽护目镜用无参描述 id 翻译被运输物品名，精妙存储等含 %s 占位的名字会残留字面 %s
        if (mixinClassName.endsWith("fix.create.ChuteGoggleItemNameMixin")) {
            return isModLoaded("create");
        }

        // 移动结构上的挂载容器菜单只接受 9 的倍数槽位，限量木桶等 1~8 槽容器无法右键打开
        if (mixinClassName.endsWith("fix.create.MountedStorageMenusMixin")) {
            return isModLoaded("create");
        }

        // 挂载存储 read 时补建精致存储影子 BE（需要 Provider 装载升级/设置 NBT）
        if (mixinClassName.endsWith("fix.create.MountedStorageManagerMixin")) {
            return isModLoaded("create") && isModLoaded("sophisticatedstorage");
        }

        // 移动结构上 SS 容器的手持物品交互（开口面装升级/存物）
        if (mixinClassName.endsWith("fix.create.AbstractContraptionEntityInteractionMixin")) {
            return isModLoaded("create") && isModLoaded("sophisticatedstorage");
        }

        // 装置上应用 SS tier 升级需要读取 SS 的私有「tier 升级 → 目标方块」映射
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.compat.sophisticatedstorage")) {
            return isModLoaded("create") && isModLoaded("sophisticatedstorage");
        }

        // Sable 单方块子关卡的渲染路径不调用方块模型的 getModelData 钩子，
        // 精致存储等把逐格显示物烘进模型的模组会丢失物品图标（只剩 BE 数量显示）
        if (mixinClassName.endsWith("fix.sable.SingleBlockSubLevelModelDataMixin")) {
            return isModLoaded("sable");
        }

        // CoFH Core 处理工具提示首行时对 siblings 直接 removeIf，AE2 等界面传入的是不可变列表，
        // 会抛 UnsupportedOperationException 导致渲染线程崩溃
        if (mixinClassName.endsWith("fix.cofh_core.CoreClientEventsMixin")) {
            return isModLoaded("cofh_core");
        }

        // steampowered 的金属齿轮把 Flywheel 视觉注册成了 SingleAxisRotatingVisual.shaft，
        // 方块形态只渲染杆子、不渲染轮盘；改用齿轮自身的烘焙模型
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.steampowered")) {
            return isModLoaded("steampowered");
        }

        // Mekanism solar/wind machines running inside Compact Machines dimensions
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.feature.mekanism.")) {
            if (mixinClassName.endsWith("MekMMSolarCheckMixin")
                    || mixinClassName.endsWith("MekMMLargeSolarNeutronActivatorMixin")) {
                return isModLoaded("mekmm") && isModLoaded("mekanism") && isModLoaded("compactmachines");
            }
            // Mekanism Advanced Generators ships its own solar panel copies in com.pocky.solarpanels
            if (mixinClassName.endsWith("SolarPanelsSolarCheckMixin")
                    || mixinClassName.endsWith("SolarPanelsSolarGeneratorMixin")) {
                return isModLoaded("mekanismadvancedgenerators") && isModLoaded("compactmachines");
            }
            return isModLoaded("mekanism") && isModLoaded("mekanismgenerators") && isModLoaded("compactmachines");
        }

        // mio_icif solar/wind machines running inside Compact Machines dimensions
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.feature.mioicif.")) {
            return isModLoaded("mio_icif") && isModLoaded("compactmachines");
        }

        // evolvedmekanism 的高级工厂槽位容量对齐 mekanism_extras（突破 64 堆叠上限）
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.balance.mekanism")) {
            return isModLoaded("mekanism");
        }

        // 星辉魔法星能力点数上限：默认抬到图谱全部节点数
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.balance.astralsorcery")) {
            return isModLoaded("astralsorcery");
        }

        // Create Ore Excavation 矿脉分享：补记矿机所有者，并按同矿脉不同玩家数给予加速/双倍产出
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.balance.createoreexcavation")) {
            return isModLoaded("createoreexcavation");
        }

        // OEI 统一后的产物与配方结果比较：让 SI 机器把两者视为同一物品
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.balance.mioicif.oei")) {
            return isModLoaded("mio_icif") && isModLoaded("oneenoughitem");
        }

        // 蒸汽隧道电力端口的 Jade 层级显示：目标类是 Jade 的类，必须装了 Jade 才能应用
        if (mixinClassName.endsWith("MioIcifSteamTunnelJadeTierMixin")) {
            return isModLoaded("mio_icif") && isModLoaded("jade");
        }

        // mio_icif 高炉平衡：基础高炉缓冲与时长、电力纳米高炉统一 20t
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.balance.mioicif")) {
            return isModLoaded("mio_icif");
        }

        // EzUnclear 联动：核反应堆爆炸改为「挂起 → 聊天确认后引爆」，需要两个模组同时在场
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.ezunclear")) {
            return isModLoaded("mio_icif") && isModLoaded("ezunclear");
        }

        // JAOPCA 的 Create 压板配方按标签产出，需要跳过 super_iridium
        if (mixinClassName.endsWith("fix.jaopca.JaopcaCreatePlateRecipeMixin")) {
            return isModLoaded("jaopca") && isModLoaded("create");
        }

        if (mixinClassName.endsWith("fix.watut.PlayerStatusManagerClientMixin")) {
            return isModLoaded("watut");
        }

        if (mixinClassName.endsWith("fix.watut.PacketNBTFromServerMixin")) {
            return isModLoaded("watut");
        }

        if (mixinClassName.endsWith("fix.emi.ItemEmiStackTooltipMixin")
                || mixinClassName.endsWith("fix.emi.EmiTagsRawValuesMixin")) {
            return isModLoaded("emi");
        }

        if (mixinClassName.endsWith("fix.emi.EmiSearchMixin")
                || mixinClassName.endsWith("fix.emi.EmiSearchCompiledQueryMixin")) {
            return isModLoaded("emi");
        }

        // emi_ores 的生物群系堆栈在退出世界后（无 level）烘焙搜索时访问注册表 NPE
        if (mixinClassName.endsWith("fix.emi_ores.BiomeEmiStackNullLevelMixin")) {
            return isModLoaded("emi_ores") && isModLoaded("emi");
        }

        // wcwt 的配方页「填充物品」按钮由 EMI 的 recipe decorator 注入，
        // 而 EMI 在正式客户端默认不应用 decorator，需要 wcwt 存在时恢复
        if (mixinClassName.endsWith("fix.emi.EmiRecipeDecoratorsMixin")) {
            return isModLoaded("emi") && isModLoaded("wcwt");
        }

        // wcwt 的「填充物品」锤子按钮落点：EMI 三按钮竖向排列时不应另开一列
        if (mixinClassName.endsWith("fix.wcwt.WcwtEmiPullButtonPositionMixin")) {
            return isModLoaded("emi") && isModLoaded("wcwt");
        }

        // wcwt 的快捷栏 HUD 在第一个客户端 tick 就读取尚未加载的客户端配置，抛
        // IllegalStateException 崩掉整个客户端；未加载时回退到配置默认值
        if (mixinClassName.endsWith("fix.wcwt.WcwtClientConfigMixin")) {
            return isModLoaded("wcwt");
        }

        // SilentGear 的预制工具（GearItem）从 EMI 索引中隐藏
        if (mixinClassName.endsWith("fix.silentgear.SilentGearEmiHiderMixin")) {
            return isModLoaded("silentgear") && isModLoaded("emi");
        }

        if (mixinClassName.endsWith("fix.oneenoughitem.UtilsMixin")
                || mixinClassName.endsWith("fix.oneenoughitem.RawTagCaptureMixin")
                || mixinClassName.endsWith("shut.oei.OneenoughitemMixin")) {
            return isModLoaded("oneenoughitem");
        }

        if (mixinClassName.endsWith("fix.kaleidoscope.SoupBaseManagerMixin")
                || mixinClassName.endsWith("fix.kaleidoscope.FruitBasketBlockEntityMixin")) {
            return isModLoaded("kaleidoscope_cookery");
        }

        if (mixinClassName.endsWith("fix.tradecycling.MerchantScreenTradeCyclingMixin")) {
            return isModLoaded("trade_cycling");
        }

        if (mixinClassName.endsWith("fix.krypton.MinecraftCompressDecoderMixin")) {
            return isModLoaded("krypton");
        }

        if (mixinClassName.endsWith("fix.carryon.client.CarriedObjectRenderMixin")
                || mixinClassName.endsWith("fix.carryon.client.CarryRenderHelperMixin")) {
            return isModLoaded("carryon");
        }

        if (mixinClassName.endsWith("fix.ramization.SmartGCSchedulerMixin")) {
            return isModLoaded("ramization");
        }

        // create_connected refreshes item visibility through the JEI runtime API, which TMRV locks too early
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.createconnected")) {
            return isModLoaded("toomanyrecipeviewers")
                    && checkIfPresent("com.hlysine.create_connected.compat.CreateConnectedJEI");
        }

        if (mixinClassName.endsWith("fix.supplementaries.ConfigButtonMixin")) {
            return isModLoaded("supplementaries");
        }

        // Language Reload 的 separateTranslations 未初始化时，Entity.toString 在区块生成线程等
        // 非客户端线程上会抛 NPE
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.languagereload")) {
            return isModLoaded("languagereload");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.iceberg")) {
            return isModLoaded("iceberg") && isModLoaded("emi");
        }

        if (mixinClassName.endsWith("fix.neoguanniao.client.BirdMovementControllerMixin")) {
            return isModLoaded("neoguanniao");
        }

        // ftbxmodcompat 的任务配方：单个任务含多个输入格时 taskIterator.next() 越界抛
        // NoSuchElementException，被 TMRV 记成上万行 broken recipe 刷屏（客户端 JEI 集成）
        if (mixinClassName.endsWith("fix.ftbxmodcompat.FtbxQuestCategoryMixin")) {
            return isModLoaded("ftbxmodcompat")
                    && (isModLoaded("jei") || isModLoaded("toomanyrecipeviewers"));
        }

        // sepals 的按类型实体查询缓存只拿 AABB 当键，不同类型共用一个键会返回错误的实体列表，
        // 调用方强转即 ClassCastException（FID 的产气效果遇到老鼠崩服）
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.sepals")) {
            return isModLoaded("sepals");
        }

        if (mixinClassName.endsWith("fix.ftbquests.RewardTypesMixin")) {
            return isModLoaded("ftbquests");
        }

        // 任务书章节图片：解锁后立即显示、渲染真实物品（默认 tooltip + R/U 查配方）、子任务跟随根任务完成
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.feature.ftbquests")) {
            return isModLoaded("ftbquests");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.buildingwands")) {
            return isModLoaded("wands");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.ae2peat")) {
            return isModLoaded("ae2peat");
        }

        // ae2fct 自带的 EMI 流体查询 mixin（emi.EmiApiAccessor / emi.EmiScreenManagerMixin）会链接失败：
        // 它给 EmiApi 的私有静态方法生成的重定向名没有真的注入，点虚拟流体物品时抛 NoSuchMethodError。
        // 实例包已停用那两个 mixin，这里由 GT 用 EMI 公开 API 重新实现同一功能
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.ae2fct.")) {
            return isModLoaded("ae2fct") && isModLoaded("ae2") && isModLoaded("emi");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.hazennstuff")) {
            return isModLoaded("hazennstuff");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.advanced_infusion")) {
            return isModLoaded("advanced_infusion");
        }

        // createcardboardthings 把配置注册为服务端配置，客户端音效事件在进世界前就读它
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.createcardboardthings")) {
            return isModLoaded("createcardboardthings");
        }

        // 动力狼连接器戴在非首个 head 槽时，动力狼的归属校验只查 head 第 0 格，导致狼不断生成消失
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.createmechanicalcompanion")) {
            return isModLoaded("createmechanicalcompanion") && isModLoaded("curios");
        }

        // avaritia_more_items 与 ThaumicEnergistics 会为同一个源质 AEKeyType 各注册一份
        // ContainerItemStrategy，AE2 对重复键直接抛异常；TE 在场时保留 TE 自己的实现
        if (mixinClassName.endsWith("fix.avaritia_more_items.AvaritiaMoreItemsEssentiaStrategyMixin")) {
            return checkIfPresent("net.weibai.avaritia_more_items.compat.ae2.ThaumicEnergisticsCompat")
                    && isModLoaded("thaumicenergistics");
        }

        // 我们的自底向上多方块结构：AMI 的 multiblock_patterns 是 [深度][高度][宽度] 且高度自上而下，
        // 无法直接手写校对，所以由 GTMultiblockStructures 解析后注入 AMI 的图案表
        if (mixinClassName.endsWith("fix.avaritia_more_items.GTMultiblockPatternsMixin")) {
            return checkIfPresent("net.weibai.avaritia_more_items.common.blocks.abstracts.multiblock.pattern.AMiBlockPatternReloadListener");
        }

        // AMI 的匹配配方把每 tick 能耗存成 int，并行倍率放大后会溢出；这个 mixin 给它挂一个
        // 额外携带精确值的访问器，只在 AMI 存在时才有意义
        if (mixinClassName.endsWith("feature.avaritia_more_items.GTExactEnergyMixin")) {
            return checkIfPresent("net.weibai.avaritia_more_items.common.blocks.abstracts.multiblock.recipe.MatchedMultiblockRecipe");
        }

        // Architectury 的事件监听器列表在分发过程中被注册/注销会抛 ConcurrentModificationException，
        // 把 EventImpl 的列表替换成迭代时取快照的实现
        if (mixinClassName.endsWith("fix.architectury.ArchitecturyEventListMixin")) {
            return isModLoaded("architectury")
                    && checkIfPresent("dev.architectury.event.EventFactory$EventImpl");
        }

        // Astral Sorcery 2.0.1：创意标签在专用服务器上会崩，降星点 tick 会 CME，新生成区块的降星点需要补激活
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.astralsorcery")) {
            return isModLoaded("astralsorcery");
        }

        // Biomes O' Plenty 的「异常方块」（错误方块）：限制为只随机原版方块并降速
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.biomesoplenty")) {
            return isModLoaded("biomesoplenty");
        }

        if (mixinClassName.endsWith("fix.ae2helpers.WcwtEmiRecipeHandlerMixin")) {
            return isModLoaded("ae2helpers") && isModLoaded("wcwt") && isModLoaded("emi");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.compat.aiimprovements")) {
            return isModLoaded("aiimprovements");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.ae2helpers.")) {
            return isModLoaded("ae2helpers") && isModLoaded("wcwt");
        }

        // AppliedFlux 的感应卡侧栏与 ae2helpers 的导入卡：把导入槽并入感应卡侧栏
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.appflux.")) {
            return isModLoaded("appflux") && isModLoaded("ae2helpers");
        }

        // extendedae_plus 给样板供应器的 AppliedFlux 升级栏少分配 1 格，这里补上
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.extendedaeplusslots.")) {
            return isModLoaded("extendedae_plus") && isModLoaded("appflux") && isModLoaded("ae2helpers");
        }

        // GoldenTweaks 接管的「合成结果导入卡」逻辑（方块形 + 面板形）
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.ae2helpersblock.")) {
            return isModLoaded("ae2helpers") && isModLoaded("appflux");
        }

        if (mixinClassName.endsWith("fix.ae2.NameSearchPredicateMixin")) {
            return isModLoaded("ae2");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.ae2.")) {
            return isModLoaded("ae2") && isModLoaded("emi");
        }

        // AEQC 的「收藏缺失项」按钮同样走 JEI 内部类，纯 EMI 下不可用，改接 EMI 收藏夹
        if (mixinClassName.endsWith("fix.aeqc.BookmarkMissingButtonMixin")) {
            return isModLoaded("aeqc") && isModLoaded("emi");
        }

        // AEQC 取悬停物品时直接解引用 JEI 运行时，而它在进入存档后、EMI 重建完成前仍是 null，
        // 此时按快捷键会抛 NPE；这个守卫让它在没有运行时的时候返回空
        if (mixinClassName.endsWith("fix.aeqc.JeiUtilRuntimeGuardMixin")) {
            return isModLoaded("aeqc");
        }

        if (mixinClassName.endsWith("fix.thaumcraft.ThaumatoriumOutputMixin")) {
            return isModLoaded("thaumcraft") && isModLoaded("ae2");
        }

        // Sodium 渲染方块实体时会把破坏裂纹一并套到方块实体几何上，结晶器上方的「魔法阵」正是方块实体渲染的，
        // 于是被挖时也被盖裂纹（原版本只给方块模型铺裂纹）。对结晶器跳过该装饰。
        if (mixinClassName.endsWith("fix.sodium.SodiumCrystallarieumBreakingOverlayMixin")) {
            return isModLoaded("sodium")
                    && checkIfPresent("net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer");
        }

        // Sodium draws chunks with its own renderer, so the port casing substitution needs a second
        // hook there; without Sodium the vanilla hooks handle it and this one is skipped.
        if (mixinClassName.endsWith("fix.sodium.SodiumPortHousingMixin")) {
            return isModLoaded("sodium")
                    && checkIfPresent("net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.renderblender.")) {
            if (!isModLoaded("renderblender")) {
                return false;
            }
            if (mixinClassName.endsWith("IrisCompatMixin")
                    || mixinClassName.endsWith("CosmicRenderCallMixin")) {
                return isModLoaded("iris");
            }
            return true;
        }

        // 源质罐子的 cosmic 叠加层直接引用 renderblender 的 IrisCompat，而它挂在
        // JarBlockEntityRenderer 上 —— 这个类会在 EntityRenderersEvent.RegisterRenderers
        // 分发时加载，缺 renderblender 时不跳过就会以 NoClassDefFoundError 变成
        // MixinTransformerError，直接崩在启动阶段
        if (mixinClassName.endsWith("fix.thaumcraft.JarBlockEntityRendererMixin")) {
            return isModLoaded("thaumcraft") && isModLoaded("renderblender");
        }

        if (mixinClassName.endsWith("fix.ae2autopatternupload.AEBaseScreenMixin")) {
            return isModLoaded("ae2_auto_pattern_upload") && isModLoaded("neoecoae");
        }

        if (mixinClassName.endsWith("fix.ae2autopatternupload.ProviderSelectScreenMixin")
                || mixinClassName.endsWith("fix.ae2autopatternupload.accessor.ProviderGroupAccessor")
                || mixinClassName.endsWith("fix.ae2autopatternupload.ProvidersListS2CPacketDummyMixin")) {
            return isModLoaded("ae2_auto_pattern_upload");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.linearbearing")) {
            return isModLoaded("linearbearing");
        }

        // ldlib2：客户端专属的 ItemSlot#xeiPhantom 在专用服务器上会加载 Renderable 崩服
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.ldlib2")) {
            return isModLoaded("ldlib2");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.lzxnonefate")) {
            return isModLoaded("lzxnonefate");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.ae2autopatternupload")) {
            return isModLoaded("ae2_auto_pattern_upload") && isModLoaded("ae2peat");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.aeronautics_curios_compat")) {
            return isModLoaded("aeronautics_curios_compat");
        }

        if (mixinClassName.endsWith("fix.extendedae_plus.JeiRuntimeCompatMixin")) {
            return isModLoaded("extendedae_plus") && isModLoaded("toomanyrecipeviewers") && isModLoaded("emi");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.extendedae_plus")) {
            return isModLoaded("extendedae_plus") && isModLoaded("extendedae") && isModLoaded("patternbetter");
        }

        // 深海任务界面在 create_submarine 更新后由 WelcomeScreen 改名为 UpdateScreen
        if (mixinClassName.endsWith("fix.createsubmarine.DeepSeasUpdateScreenMixin")) {
            return checkIfPresent("com.maxenonyme.createsubmarine.submarine.client.DeepSeasUpdateScreen");
        }

        // 深海：进入主菜单时的光敏性安全须知界面
        if (mixinClassName.endsWith("fix.createsubmarine.DeepSeasSafetyScreenMixin")) {
            return checkIfPresent("com.maxenonyme.createsubmarine.submarine.client.DeepSeasSafetyScreen");
        }

        // 深海：首次进入主菜单时的水压模型选择界面（不询问，保持配置默认值）
        if (mixinClassName.endsWith("fix.createsubmarine.PressureModelScreenMixin")) {
            return checkIfPresent("com.maxenonyme.createsubmarine.submarine.client.PressureModelScreen");
        }

        // 深海：主界面/暂停界面上 Create 菜单按钮下方那颗「深海设置」按钮
        if (mixinClassName.endsWith("fix.createsubmarine.DeepSeasMenuButtonMixin")) {
            return checkIfPresent("com.maxenonyme.createsubmarine.submarine.client.DeepSeasMenuButton");
        }

        // 深海：戴 Create 护目镜时船壳方块上多出来的「基础深度」提示
        if (mixinClassName.endsWith("fix.createsubmarine.GogglesDepthTooltipMixin")) {
            return checkIfPresent(
                    "com.maxenonyme.createsubmarine.submarine.client.CreateSubmarineClientEvents");
        }

        if (mixinClassName.endsWith("fix.ae2cs.AECSAdditionalModelsMixin")) {
            return checkIfPresent("io.github.lounode.ae2cs.common.init.client.AECSAdditionalModels");
        }

        // ae2cs 熵变反应室加速卡过多时卡住：钳制有效速度倍率
        if (mixinClassName.endsWith("fix.ae2cs.EntropyReactionChamberSpeedMixin")) {
            return isModLoaded("ae2cs");
        }

        // ae2cs 机器输入槽包装器「模拟抽取有、实际抽取无」，Create 溜槽等外部物流按模拟结果取物会无限复制
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.ae2cs.")) {
            return isModLoaded("ae2cs");
        }

        if (mixinClassName.endsWith("fix.fancymenu.MainThreadTaskExecutorMixin")) {
            return isModLoaded("fancymenu");
        }

        if (mixinClassName.endsWith("fix.tmrv.JEIPluginManagerMixin")) {
            return isModLoaded("toomanyrecipeviewers");
        }

        // PackagedAuto 的 JEI 子类型解释器对不带数据组件的裸 package 物品
        // 调用 List.of(null, null) 会 NPE，需在 JEI/TMRV 存在时修复
        if (mixinClassName.endsWith("fix.packagedauto.PackageItemSubtypeInterpreterMixin")) {
            return isModLoaded("packagedauto") && (isModLoaded("jei") || isModLoaded("toomanyrecipeviewers"));
        }

        if (mixinClassName.endsWith("fix.papi.ClientWorldLeaveCleanupMixin")) {
            return isModLoaded("papi");
        }

        // TMRV 的滚动网格/滑条与九宫格绘制：修复滚轮不滚动（被 EMI 当翻页）与滑条贴图错位
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.tmrv")) {
            if (mixinClassName.endsWith("TmrvRecipeScreenScrollMixin")) {
                return isModLoaded("emi") && isModLoaded("toomanyrecipeviewers");
            }
            return isModLoaded("toomanyrecipeviewers");
        }

        // EMI 的 TooltipQuery#getText 没判 getTooltipText() 的 null（有些模组会返回 null）
        if (mixinClassName.endsWith("fix.emi.TooltipQueryMixin")) {
            return isModLoaded("emi");
        }

        // EMI 重载阶段那行红字「延迟较大」：它按 10~500ms 的 worry 判定，我们这边合法阶段是秒级
        if (mixinClassName.endsWith("fix.emi.EmiReloadWorryMixin")) {
            return isModLoaded("emi");
        }

        // 星辉的流明配方会被重复注册，TMRV 的 Category$Recipe#setPlugin 抛裸异常把它们丢掉
        if (mixinClassName.endsWith("fix.tmrv.TmrvRecipeSetPluginMixin")) {
            return isModLoaded("toomanyrecipeviewers");
        }

        // 要素来源页的 EMI「每批材料」卡顿修复。页面已由神秘时代本体提供
        // （thaumcraft:aspect_sources），所以这里只需要神秘时代 + TMRV + EMI，
        // 不再需要旧的独立模组 scex_aspect_jei。
        if (mixinClassName.endsWith("fix.thaumcraft.AspectSourceRecipeCostMixin")) {
            return isModLoaded("thaumcraft") && isModLoaded("toomanyrecipeviewers") && isModLoaded("emi");
        }

        // Moonlight 客户端启动时后台线程抓取 GitHub 上的 hub 信息，网络不通时超时并刷 WARN 日志
        if (mixinClassName.endsWith("shut.MoonlightHubFetchMixin")) {
            return FMLEnvironment.dist.isClient() && isModLoaded("moonlight");
        }

        if (mixinClassName.endsWith("shut.AEKeyLegacyComponentLoggerMixin")) {
            return isModLoaded("ae2") && isModLoaded("northstar");
        }

        if (mixinClassName.endsWith("fix.ponder.BakedModelBuffererImplMixin")) {
            return checkIfPresent("net.createmod.catnip.impl.client.render.model.BakedModelBuffererImpl");
        }

        // PonderForKaleidoscopeCookery 用旧版 3 参 RecipeRecord 构造器
        // （Kaleidoscope Cookery 1.5.1 已加 flexRecipe 参数），按 W 思索菜谱会 NoSuchMethodError 崩溃
        if (mixinClassName.endsWith("fix.ponderforkc.RecipeItemScenesMixin")) {
            return isModLoaded("ponderforkc");
        }

        // 聚变反应堆的储罐容量只在「燃烧速率变化」时重算，刚成型 / 重新加载后 maxWater 保持 0，
        // 水进不去（上游 mekanism/Mekanism#8281）。成型与速率应用后强制重算一次。
        if (mixinClassName.endsWith("fix.mek.FusionReactorWaterCapacityMixin")) {
            return isModLoaded("mekanism") && isModLoaded("mekanismgenerators");
        }

        // 物流管道在途 stack / 流向预测缓存上限：防止超大堆叠容器把管道 tick 拖成无限计算并 OOM
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.mekanism.")) {
            return isModLoaded("mekanism");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.mekanismextras")) {
            return isModLoaded("mekanism_extras") && isModLoaded("mekmm") && isModLoaded("emi");
        }

        // mio_icif 压缩机菜单：漏在界面外的扩展槽没有被算进机器格，导致菜单下标 7（背包第一格）
        // 被当成机器槽、升级槽起始下标错位（菜单逻辑在服务端执行，且不依赖 EMI，单独放行）
        if (mixinClassName.endsWith("fix.mioicif.MioIcifCompressorMenuMixin")
                || mixinClassName.endsWith("fix.mioicif.MioIcifBaseMenuSlotFixMixin")) {
            return isModLoaded("mio_icif");
        }

        // mio_icif 的 EMI 配方页只对粉碎机/混合机用了配方输入数量，压缩机等 N 合 1 的配方全显示成 1
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.mioicif")) {
            if (mixinClassName.endsWith("MioIcifEmiRecipeMixin")) {
                return isModLoaded("mio_icif") && isModLoaded("emi");
            }
            // 采矿镭射枪：按 FTB Chunks 领地规则阻止弹体破坏方块
            if (mixinClassName.endsWith("MioIcifLaserMinerClaimMixin")) {
                return isModLoaded("mio_icif") && isModLoaded("ftbchunks");
            }
            return isModLoaded("mio_icif");
        }

        if (mixinClassName.endsWith("fix.ftbquests.TranslationManagerDummyMixin")) {
            return isModLoaded("ftbquests") && isModLoaded("ftbquestslangsplitter");
        }

        if (mixinClassName.endsWith("fix.ftbquests.ChapterImageConfigGroupDummyMixin")) {
            return checkIfPresent("dev.ftb.mods.ftbquests.client.gui.quests.ChapterImageButton$3")
                    && checkIfPresent("ru.hollowhorizon.additions.questing.mixins.ChapterImageConfigGroupMixin");
        }

        // Certain Questing Additions 的 IconMixin 把「实体图标」回调挂到了 Icon.getIcon 上，
        // 而回调里的客户端渲染类在专用服务器上不存在，解析一次图标就崩服（见 CqaClientIconASM）
        if (mixinClassName.endsWith("fix.cqa.EntityIconDummyMixin")) {
            return isModLoaded("certain_questing_additions");
        }

        // AcceleratedRendering 的 FTB Library 界面批处理会打乱任务书/配置编辑界面的渲染次序、
        // 裁剪与物品打光（物品光照丢失、模型溢出外框、矩形缺失、文字发虚）；
        // 安装任务书时关闭该特性，让 FTB 界面回退原版管线
        if (mixinClassName.endsWith("fix.ftbquests.FtbAccelerationDisableMixin")) {
            return isModLoaded("ftbquests")
                    && checkIfPresent("com.github.argon4w.acceleratedrendering.features.mods.ModsFeature");
        }

        if (mixinClassName.endsWith("fix.carryon.PickupHandlerDummyMixin")) {
            return isModLoaded("carryon") && isModLoaded("carryonaerocompat");
        }

        // c2me OpenCL 加速在屏幕底部显示的 "Compiling ..." 进度文本：吞掉写入，保持 PROGRESS_TEXT 为 null
        if (mixinClassName.endsWith("shut.C2meOpenClProgressOverlayMixin")) {
            return checkIfPresent("com.ishland.c2me.opts.accel.opencl.common.gen.OpenCLDevice");
        }

        // c2me 的“实验性版本”警告界面：启动时自动点掉
        if (mixinClassName.endsWith("shut.C2meExperimentalWarningScreenMixin")) {
            return checkIfPresent("com.ishland.c2me.base.common.client_warning.ModExperimentalWarningScreen");
        }

        // 对于原版类的 mixin 应启用模组检查
        if (mixinClassName.contains("net.fodoth.skina.goldentweaks.mixin.shut.TouhouLostMaidLoggerMixin")) {
            return isModLoaded("touhou_lost_maid");
        }

        if (mixinClassName.endsWith("shut.FlavorImmersedDailyLoggerMixin")) {
            return isModLoaded("flavor_immersed_daily");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.feature.touhoulostmaid")) {
            return isModLoaded("touhou_little_maid") && isModLoaded("touhou_lost_maid");
        }

        // 女仆照片/智能板放置：备份复原的女仆 MAID_INFO 缺少 Owner 时 getUUID 会 NPE
        if (mixinClassName.endsWith("fix.touhoulittlemaid.AbstractStoreMaidItemMixin")) {
            return isModLoaded("touhou_little_maid");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.feature.flavorimmerseddaily")) {
            return isModLoaded("flavor_immersed_daily");
        }

        if (mixinClassName.endsWith("balance.flavorimmerseddailyargo.AnimalSpawningMixin")) {
            return isModLoaded("flavor_immersed_daily_argo");
        }

        // 田鼠吃奇点迭代的富铀作物后获得辐射：同时链接 FID Argo 与 mio_icif 的类
        if (mixinClassName.endsWith("fix.flavorimmerseddailyargo.MouseUraniumRadiationMixin")) {
            return isModLoaded("flavor_immersed_daily_argo") && isModLoaded("mio_icif");
        }

        if (mixinClassName.endsWith("fix.ftbultimine.VanillaCropLikeHandlerMixin")) {
            return isModLoaded("ftbultimine") && isModLoaded("supplementaries") && isModLoaded("thaumicbases");
        }

        if (mixinClassName.endsWith("fix.thaumcraft.AuraNodeHungryMixin")) {
            return isModLoaded("thaumcraft");
        }

        if (mixinClassName.endsWith("fix.thaumcraft.AuraNodeBiomeConversionMixin")
                || mixinClassName.endsWith("fix.thaumcraft.ThaumcraftBiomeMutationMixin")) {
            return isModLoaded("thaumcraft");
        }

        // references Thaumic Bases' redlon stem block
        if (mixinClassName.endsWith("fix.thaumcraft.CropUtilsMixin")) {
            return isModLoaded("thaumcraft") && isModLoaded("thaumicbases");
        }

        if (mixinClassName.endsWith("feature.thaumcraft.ThaumcraftGolemEntityMixin")
                || mixinClassName.endsWith("feature.thaumcraft.GolemPathingMixin")
                || mixinClassName.endsWith("feature.thaumcraft.GolemConfigRuntimeMixin")
                || mixinClassName.endsWith("feature.thaumcraft.GolemHarvestGoalMixin")
                || mixinClassName.endsWith("feature.thaumcraft.GolemReturnHomeGoalMixin")) {
            return isModLoaded("thaumcraft");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.thaumcraftcelestial")) {
            return isModLoaded("thaumcraftcelestial");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.thaumicbases")) {
            if (mixinClassName.endsWith("ThaumicCropFarmlandMixin")) {
                return isModLoaded("thaumicbases") && isModLoaded("farmersdelight");
            }
            return isModLoaded("thaumicbases");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.feature.thaumichorizons")) {
            return isModLoaded("thaumichorizons");
        }

        // 神秘能源：奥术合成终端接 Polymorph 需两者都在；源质元件工作台的升级槽修复只需 thaumicenergistics
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.thaumicenergistics")) {
            if (mixinClassName.endsWith("ArcaneCraftingTerminalMixin")) {
                return isModLoaded("thaumicenergistics") && isModLoaded("polymorph");
            }
            return isModLoaded("thaumicenergistics");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.thaumictinkerer")) {
            return isModLoaded("thaumic_tinkerer");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.thaumichorizons")) {
            return isModLoaded("thaumichorizons");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.thermal")) {
            return isModLoaded("thermal");
        }

        // 结晶器的「光谱墨法结晶」专业化升级：目标来自 thermal_expansion / thermal 本体，且引用光谱的配方类
        if (mixinClassName.endsWith("feature.thermal.MachineCrystallizerSpectrumMixin")
                || mixinClassName.endsWith("feature.thermal.CrystallizerRecipeManagerSpectrumMixin")
                || mixinClassName.endsWith("feature.thermal.MachineSpectrumAdditiveMixin")) {
            return isModLoaded("thermal") && isModLoaded("thermal_expansion") && isModLoaded("spectrum");
        }

        // 流体精炼机的「塔板分馏提取」专业化升级：目标 MachineRefineryBlockEntity 来自 thermal_expansion
        if (mixinClassName.endsWith("feature.thermal.MachineRefineryDistillationMixin")) {
            return isModLoaded("thermal") && isModLoaded("thermal_expansion");
        }

        // 急速冷冻机的「骤冷析晶程序」专业化升级：目标 MachineChillerBlockEntity 来自 thermal_expansion
        if (mixinClassName.endsWith("feature.thermal.MachineChillerRareMetalMixin")) {
            return isModLoaded("thermal") && isModLoaded("thermal_expansion");
        }

        // 熔岩炉的「地核能量熔融」专业化升级：目标 MachineCrucibleBlockEntity 来自 thermal_expansion
        if (mixinClassName.endsWith("feature.thermal.MachineCrucibleLavaMixin")) {
            return isModLoaded("thermal") && isModLoaded("thermal_expansion");
        }

        // Thermal 机器超频到 1 tick 以下转并行：目标 MachineBlockEntity 来自 thermal 本体；
        // 专业化提示改写与升级读取 accessor 也只依赖 thermal 本体
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.feature.thermal")) {
            return isModLoaded("thermal");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.patchouli")) {
            return isModLoaded("patchouli");
        }

        // Polymorph 的 JEI 插件引用打包内 JEI 19.x 不存在的 IRecipeTransferListener，加载即抛
        // NoClassDefFoundError。保留插件并让其在 JEI 19.x 上工作（转移后选中配方）。
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.polymorph")) {
            if (mixinClassName.endsWith("RecipeTransferUtilMixin")) {
                return isModLoaded("polymorph") && (isModLoaded("jei") || isModLoaded("toomanyrecipeviewers"));
            }
            return isModLoaded("polymorph");
        }

        // 神秘使自然刷新权重改由 GoldenTweaks 配置控制：重定向 BiomeModifier 里那两处权重读取
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.balance.thaumicconcilium")) {
            return checkIfPresent(
                    "com.ilya3point999k.thaumicconcilium.common.entities.mobs.thaumaturge.ThaumaturgeModule$Spawns");
        }

        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.balance.irons_jewelry")) {
            return isModLoaded("irons_jewelry");
        }

        // aeallpattern 的聚合样板展开缓存（匿名 LinkedHashMap 子类）上限过高，单独降档
        if (mixinClassName.endsWith("fix.aeallpattern.AeAllPatternCacheCapMixin")) {
            return checkIfPresent("io.github.langqi99.aeallpattern.aggregate.AggregatePatternExpander$1");
        }

        // 烘焙坊发酵罐只认本模组的全麦面粉，物品统一后需同时接受 OEI 替换后的物品
        if (mixinClassName.endsWith("fix.bakeries.FermentationTankBlockMixin")) {
            return isModLoaded("oneenoughitem")
                    && checkIfPresent("com.renyigesai.bakeries.common.blocks.FermentationTankBlock");
        }

        // mekanicalcreate 的候选配方目录内层 HashMap 无上限，替换为有界 LRU
        if (mixinClassName.endsWith("fix.mekanicalcreate.MekanicalCreateCandidateCacheMixin")
                || mixinClassName.endsWith("fix.mekanicalcreate.MekanicalCreateCandidateIndexMixin")) {
            return checkIfPresent("io.github.langqi99.mekanicalcreate.content.SimulationRecipeResolver");
        }

        // mekanicalcreate 的全物品去重是 O(n²)，换成哈希集合
        if (mixinClassName.endsWith("fix.mekanicalcreate.MekanicalCreateDistinctStacksMixin")) {
            return checkIfPresent("io.github.langqi99.mekanicalcreate.content.SimulationRecipeResolver");
        }

        // mekanicalcreate 的展示原料多重集比较是 O(n²)，大标签改用计数表
        if (mixinClassName.endsWith("fix.mekanicalcreate.MekanicalCreateIngredientMatchMixin")) {
            return checkIfPresent("io.github.langqi99.mekanicalcreate.content.SimulationRecipeResolver");
        }

        // mekanicalcreate 的逐 tick 充电模拟上限 100 万次，改一次性充满
        if (mixinClassName.endsWith("fix.mekanicalcreate.MekanicalCreateChargeLoopMixin")) {
            return checkIfPresent("io.github.langqi99.mekanicalcreate.content.SimulationRecipeResolver");
        }

        // mekanicalcreate 的两趟配方目录预计算（11.1s）提前到重载起步时预热
        if (mixinClassName.endsWith("fix.mekanicalcreate.MekanicalCreateDeferredRecipesMixin")) {
            return checkIfPresent("io.github.langqi99.mekanicalcreate.content.SimulationRecipeResolver");
        }

        if (mixinClassName.endsWith("fix.mekanicalcreate.EmiReloadPrewarmMixin")) {
            return isModLoaded("emi");
        }

        // AcademyCraft：技能伤害加成、热力硬币弹药兼容等
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.feature.academy")) {
            return isModLoaded("academy");
        }

        // AcademyCraft 音效未成功注册时 AbilityLoopSoundManager.tick 访问未绑定 Holder 会崩溃
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.academy")) {
            return isModLoaded("academy");
        }

        // zstdnet：端口标签重定位需要 mcwifipnp 的界面；聊天提示关闭只依赖 zstdnet
        if (mixinClassName.startsWith("net.fodoth.skina.goldentweaks.mixin.fix.zstdnet.")) {
            if (mixinClassName.endsWith("ZstdShareToLanPortLabelMixin")) {
                return isModLoaded("zstdnet") && isModLoaded("mcwifipnp");
            }
            return isModLoaded("zstdnet");
        }

        // applied_kjs 的 AppliedKJSServerState 共享 HashMap/HashSet 被区块加载线程与 tick 线程并发访问会 CME
        if (mixinClassName.endsWith("fix.appliedkjs.AppliedKjsServerStateDummyMixin")) {
            return isModLoaded("applied_kjs");
        }

        // 女仆核心：禁用首次进入世界的教程自动弹窗
        if (mixinClassName.endsWith("fix.maidsoulcore.NoviceTutorialAutoPopupMixin")) {
            return isModLoaded("maidsoulcore");
        }

        // 女仆核心：K/V 快捷键只在游戏内触发（打开界面时不响应）
        if (mixinClassName.endsWith("fix.maidsoulcore.AuiConsoleKeyHandlerClientInputMixin")) {
            return isModLoaded("maidsoulcore");
        }

        // 女仆核心：心契誓约大模型连接总开关（客户端配置，配置未加载时自动放行）
        if (mixinClassName.endsWith("fix.maidsoulcore.MaidSoulOwnerChatPacketMixin")
                || mixinClassName.endsWith("fix.maidsoulcore.MaidSoulRuntimeMixin")
                || mixinClassName.endsWith("fix.maidsoulcore.OpenAiCompatibleClientMixin")) {
            return isModLoaded("maidsoulcore");
        }

        // 女仆核心 / 心契誓约：快捷键在非本模组界面中不再触发
        if (mixinClassName.endsWith("fix.maid.KeyMappingMaidHotkeyScreenGuardMixin")) {
            return isModLoaded("maidsoulcore") || isModLoaded("maidmarriage");
        }

        // 女仆核心 AUI 控制台输入法：把 ApricityUI 界面加入 IMBlocker 的白名单
        if (mixinClassName.endsWith("fix.imblocker.IMBlockerConfigMixin")) {
            return isModLoaded("imblocker");
        }

        // REMI（Reliable EMI）给 EMI 注入的「工作站」侧栏在酿造台界面会额外画出酿造列表并挤占 GUI
        if (mixinClassName.endsWith("fix.remi.RemiBrewingWorkstationSidebarMixin")) {
            return isModLoaded("remi") && isModLoaded("emi");
        }

        // pipezretriever 在 Pipez 抽取界面上方加的 Extract/Retrieve 模式按钮：右移贴住右边框并汉化
        if (mixinClassName.endsWith("fix.pipezretriever.ExtractScreenRetrieveButtonMixin")) {
            return isModLoaded("pipezretriever") && isModLoaded("pipez");
        }

        // Apotheosis 的词缀掉落规则找不到可用词缀时原版直接打 ERROR 刷屏，这里降级为 debug（见 shut/AffixLootRuleLogMixin）
        if (mixinClassName.endsWith("shut.AffixLootRuleLogMixin")) {
            return isModLoaded("apotheosis");
        }

        // tipsmod 的提示文本使用 § 颜色码；原版换行会把断点处的样式当作后续文本的基准样式，
        // 高亮词被拆开时下一行的 §r 会重置回高亮色，导致整行都被染色
        if (mixinClassName.endsWith("fix.tipsmod.TipRendererLegacyWrapMixin")) {
            return isModLoaded("tipsmod");
        }

        return true;
    }

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass,
                         String mixinClassName, IMixinInfo mixinInfo) {

        ExspectrimentsASM.patch(targetClassName, targetClass);
        AppliedKjsASM.patch(targetClassName, targetClass);
        CarryOnAeroCompatASM.patch(targetClassName, targetClass);
        CataclysmParticleCompatASM.patch(targetClassName, targetClass);
        CqaClientIconASM.patch(targetClassName, targetClass);
        LinearbearingASM.patch(targetClassName, targetClass);
        Ae2ApuASM.patch(targetClassName, targetClass);
        Ldlib2ASM.patch(targetClassName, targetClass);
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass,
                          String mixinClassName, IMixinInfo mixinInfo) {
        if (mixinClassName.endsWith("fix.acceleratedrendering.SimpleBakedModelMixin")) {
            GTModelCacheASM.patch(targetClass);
        }
        if (mixinClassName.endsWith("fix.citresewn.ItemStackMixin")) {
            CITLazyCacheASM.patch(targetClass);
        }
        if (mixinClassName.endsWith("fix.ae2autopatternupload.AEBaseScreenMixin")) {
            targetClass.methods.stream()
                    .filter(method -> method.name.equals("ae2apu$attachButton")
                            || method.name.endsWith("$extendedae_plus$eap$addUploadButton")
                            || method.name.endsWith("$extendedae_plus$eap$ensureUploadButton"))
                    .forEach(method -> {
                        method.instructions.clear();
                        method.tryCatchBlocks.clear();
                        method.localVariables = null;
                        method.visibleLocalVariableAnnotations = null;
                        method.invisibleLocalVariableAnnotations = null;
                        method.instructions.add(new InsnNode(Opcodes.RETURN));
                    });
        }

        if (mixinClassName.endsWith("fix.extendedae_plus.AEBaseScreenMixin")) {
            targetClass.methods.stream()
                    .filter(method -> method.name.endsWith("eap$appendPageAfterPatternsLabel"))
                    .forEach(method -> {
                        method.instructions.clear();
                        method.tryCatchBlocks.clear();
                        method.localVariables = null;
                        method.visibleLocalVariableAnnotations = null;
                        method.invisibleLocalVariableAnnotations = null;
                        method.instructions.add(new InsnNode(Opcodes.RETURN));
                    });
        }

        FTBQuestsLangSplitterASM.patch(targetClassName, targetClass);
    }
}
