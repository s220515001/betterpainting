package tfh.betterpainting;

import tfh.betterpainting.callback.PaintingInteractionHandler;
import tfh.betterpainting.component.LockedPaintingComponent;
import tfh.betterpainting.network.LockPaintingPayload;
import tfh.betterpainting.network.OpenGuiPayload;
import tfh.betterpainting.network.SelectPaintingPayload;
import tfh.betterpainting.network.TransformPaintingPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.component.ComponentType;
import net.minecraft.item.Items;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.function.CopyComponentsLootFunction;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Betterpainting implements ModInitializer {
	public static final String MOD_ID = "betterpainting";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	public static ComponentType<LockedPaintingComponent> LOCKED_PAINTING_COMPONENT;

	// 画的战利品表 ID
	public static final Identifier PAINTING_LOOT_TABLE_ID = Identifier.of("minecraft", "entities/painting");

	@Override
	public void onInitialize() {
		LOGGER.info("Better Painting initializing...");

		// 注册数据组件
		LOCKED_PAINTING_COMPONENT = Registry.register(
				Registries.DATA_COMPONENT_TYPE,
				id("locked_painting"),
				ComponentType.<LockedPaintingComponent>builder()
						.codec(LockedPaintingComponent.CODEC)
						.build()
		);

		// 注册网络包
		PayloadTypeRegistry.playC2S().register(SelectPaintingPayload.ID, SelectPaintingPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(LockPaintingPayload.ID, LockPaintingPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(TransformPaintingPayload.ID, TransformPaintingPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(OpenGuiPayload.ID, OpenGuiPayload.CODEC);

		// 注册网络包处理器
		ServerPlayNetworking.registerGlobalReceiver(SelectPaintingPayload.ID, PaintingInteractionHandler::handleSelectPainting);
		ServerPlayNetworking.registerGlobalReceiver(LockPaintingPayload.ID, PaintingInteractionHandler::handleLockPainting);
		ServerPlayNetworking.registerGlobalReceiver(TransformPaintingPayload.ID, PaintingInteractionHandler::handleTransformPainting);
		ServerPlayNetworking.registerGlobalReceiver(OpenGuiPayload.ID, (payload, context) -> {
			PaintingInteractionHandler.markPlayerBlockNext(context.player());
		});

		// 注册事件回调
		UseBlockCallback.EVENT.register(PaintingInteractionHandler::onUseBlock);
		UseEntityCallback.EVENT.register(PaintingInteractionHandler::onUseEntity);

		// ========== 替换画的战利品表 ==========
		LootTableEvents.REPLACE.register((key, original, source, registries) -> {
			if (source.isBuiltin() && PAINTING_LOOT_TABLE_ID.equals(key)) {
				// 构建新战利品池：从画实体复制锁定组件到掉落物
				LootPool.Builder poolBuilder = LootPool.builder()
						.rolls(ConstantLootNumberProvider.create(1))
						.with(ItemEntry.builder(Items.PAINTING)
								.apply(
										CopyComponentsLootFunction.builder(CopyComponentsLootFunction.Source.BLOCK_ENTITY)
												.include(LOCKED_PAINTING_COMPONENT)  // ✅ 正确方法：使用 include
								)
						);

				return LootTable.builder().pool(poolBuilder.build()).build();
			}
			return null;
		});

		LOGGER.info("Better Painting initialized successfully!");
	}

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}
}