package com.brandnewworld.client;

import com.brandnewworld.config.WorldSettings;
import com.brandnewworld.config.BrandNewWorldConfig;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.ObjIntConsumer;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Settings screen for every world generation parameter.
 *
 * <p>Opened from Mod Menu (Fabric), the mod list (NeoForge) or the "Customize" button on the
 * world creation screen. Values are saved to the global config file and are used by every
 * world created afterwards. Existing worlds keep the values they were created with.
 */
public class ConfigScreen extends Screen {
	private static final int LABEL_WIDTH = 190;
	private static final int FIELD_WIDTH = 70;
	private static final int ERROR_COLOR = 0xFFFF5555;
	private static final int NORMAL_COLOR = 0xFFE0E0E0;

	/** One numeric option: its name, how to read and write it, and the allowed range. */
	private record IntOption(String key, ToIntFunction<WorldSettings> getter, ObjIntConsumer<WorldSettings> setter, int min, int max) {
	}

	/** One on/off option. */
	private record BoolOption(String key, Predicate<WorldSettings> getter, BiConsumer<WorldSettings, Boolean> setter) {
	}

	/** A titled group of options, shown in this order. */
	private record Section(String key, List<IntOption> numbers, List<BoolOption> toggles) {
	}

	private static final List<Section> SECTIONS = List.of(
		new Section("generation", List.of(), List.of(
			new BoolOption("sea_islands", s -> s.seaIslands, (s, v) -> s.seaIslands = v),
			new BoolOption("sky_islands", s -> s.skyIslands, (s, v) -> s.skyIslands = v)
		)),
		new Section("islands", List.of(
			new IntOption("island_size_chunks", s -> s.islandSizeChunks, (s, v) -> s.islandSizeChunks = v, 1, WorldSettings.MAX_SIZE_CHUNKS),
			new IntOption("max_island_pieces", s -> s.maxIslandPieces, (s, v) -> s.maxIslandPieces = v, 1, WorldSettings.MAX_ISLAND_PIECES),
			new IntOption("spawn_island_pieces", s -> s.spawnIslandPieces, (s, v) -> s.spawnIslandPieces = v, 1, WorldSettings.MAX_ISLAND_PIECES),
			new IntOption("island_height", s -> s.islandHeight, (s, v) -> s.islandHeight = v, 0, 100),
			new IntOption("coast_roughness", s -> s.coastRoughness, (s, v) -> s.coastRoughness = v, 0, 20),
			new IntOption("coast_shape", s -> s.coastShape, (s, v) -> s.coastShape = v, 0, 100),
			new IntOption("shore_slope", s -> s.shoreSlope, (s, v) -> s.shoreSlope = v, 2, 64)
		), List.of()),
		new Section("shapes", List.of(
			new IntOption("one_piece_weight", s -> s.onePieceWeight, (s, v) -> s.onePieceWeight = v, 0, 100),
			new IntOption("two_piece_weight", s -> s.twoPieceWeight, (s, v) -> s.twoPieceWeight = v, 0, 100),
			new IntOption("larger_weight", s -> s.largerWeight, (s, v) -> s.largerWeight = v, 0, 100)
		), List.of()),
		new Section("islets", List.of(
			new IntOption("islet_percent", s -> s.isletPercent, (s, v) -> s.isletPercent = v, 0, 100),
			new IntOption("islet_min_chunks", s -> s.isletMinChunks, (s, v) -> s.isletMinChunks = v, 1, WorldSettings.MAX_ISLET_CHUNKS),
			new IntOption("islet_max_chunks", s -> s.isletMaxChunks, (s, v) -> s.isletMaxChunks = v, 1, WorldSettings.MAX_ISLET_CHUNKS),
			new IntOption("islet_height", s -> s.isletHeight, (s, v) -> s.isletHeight = v, 0, 100)
		), List.of()),
		new Section("layout", List.of(
			new IntOption("land_percent", s -> s.landPercent, (s, v) -> s.landPercent = v, 1, WorldSettings.MAX_LAND_PERCENT)
		), List.of(
			new BoolOption("mushroom_fields", s -> s.mushroomFields, (s, v) -> s.mushroomFields = v)
		)),
		new Section("sky", List.of(
			new IntOption("sky_spacing_chunks", s -> s.skySpacingChunks, (s, v) -> s.skySpacingChunks = v, 8, 64),
			new IntOption("sky_island_chance", s -> s.skyIslandChance, (s, v) -> s.skyIslandChance = v, 0, 100),
			new IntOption("sky_small_islands", s -> s.skySmallIslands, (s, v) -> s.skySmallIslands = v, 0, 8),
			new IntOption("sky_island_size", s -> s.skyIslandSize, (s, v) -> s.skyIslandSize = v, 25, 200),
			new IntOption("sky_min_height", s -> s.skyMinHeight, (s, v) -> s.skyMinHeight = v, 64, WorldSettings.MAX_SKY_HEIGHT),
			new IntOption("sky_max_height", s -> s.skyMaxHeight, (s, v) -> s.skyMaxHeight = v, 64, WorldSettings.MAX_SKY_HEIGHT),
			new IntOption("sky_ground_clearance", s -> s.skyGroundClearance, (s, v) -> s.skyGroundClearance = v, 8, 128)
		), List.of())
	);

	/** Pairs of options where the first must not be larger than the second (key of the smaller, key of the larger). */
	private static final List<String[]> RANGES = List.of(
		new String[] {"islet_min_chunks", "islet_max_chunks"},
		new String[] {"sky_min_height", "sky_max_height"}
	);

	private final Screen parent;
	/** Values being edited. Only written to the config file when "Done" is pressed. */
	private WorldSettings working;
	private final List<EditBox> invalidFields = new ArrayList<>();
	/** Number fields by option key, to check the ranges between two options. */
	private final Map<String, EditBox> fields = new HashMap<>();
	private final Map<String, IntOption> options = new HashMap<>();
	private HeaderAndFooterLayout layout;
	private ScrollableLayout scrollArea;
	private Button doneButton;

	public ConfigScreen(Screen parent) {
		super(Component.translatable("brand_new_world.config.title"));
		this.parent = parent;
		this.working = BrandNewWorldConfig.get();
	}

	@Override
	protected void init() {
		this.invalidFields.clear();
		this.fields.clear();
		this.options.clear();
		this.layout = new HeaderAndFooterLayout(this);
		this.layout.addTitleHeader(this.title, this.font);

		LinearLayout content = LinearLayout.vertical().spacing(4);
		content.defaultCellSetting().alignHorizontallyCenter();
		content.addChild(new StringWidget(Component.translatable("brand_new_world.config.note").withStyle(ChatFormatting.GRAY), this.font));

		GridLayout grid = content.addChild(new GridLayout());
		GridLayout.RowHelper rows = grid.columnSpacing(8).rowSpacing(4).createRowHelper(2);
		for (Section section : SECTIONS) {
			addSection(rows, section);
		}

		this.scrollArea = this.layout.addToContents(new ScrollableLayout(this.minecraft, content, this.layout.getContentHeight()));

		LinearLayout footer = this.layout.addToFooter(LinearLayout.horizontal().spacing(8));
		this.doneButton = footer.addChild(Button.builder(CommonComponents.GUI_DONE, button -> {
			BrandNewWorldConfig.save(this.working.sanitize());
			this.onClose();
		}).width(100).build());
		footer.addChild(Button.builder(Component.translatable("brand_new_world.config.reset"), button -> {
			this.working = new WorldSettings();
			this.rebuildWidgets();
		}).width(100).build());
		footer.addChild(Button.builder(CommonComponents.GUI_CANCEL, button -> this.onClose()).width(100).build());

		this.layout.visitWidgets(this::addRenderableWidget);
		this.updateState();
		this.repositionElements();
	}

	/** Adds a section title followed by one "label + field" row per option. */
	private void addSection(GridLayout.RowHelper rows, Section section) {
		rows.addChild(new StringWidget(Component.translatable("brand_new_world.config.section." + section.key()).withStyle(ChatFormatting.YELLOW), this.font), 2);
		for (IntOption option : section.numbers()) {
			Component label = Component.translatable("brand_new_world.config." + option.key());
			rows.addChild(new StringWidget(LABEL_WIDTH, 20, label, this.font));

			EditBox field = new EditBox(this.font, FIELD_WIDTH, 20, label);
			field.setMaxLength(6);
			field.setValue(Integer.toString(option.getter().applyAsInt(this.working)));
			field.setTooltip(Tooltip.create(Component.translatable("brand_new_world.config." + option.key() + ".tooltip")));
			field.setResponder(text -> this.onFieldChanged(field, option, text));
			this.fields.put(option.key(), field);
			this.options.put(option.key(), option);
			rows.addChild(field);
		}
		for (BoolOption option : section.toggles()) {
			Component label = Component.translatable("brand_new_world.config." + option.key());
			rows.addChild(new StringWidget(LABEL_WIDTH, 20, label, this.font));
			CycleButton<Boolean> button = CycleButton.onOffBuilder(option.getter().test(this.working))
				.displayOnlyValue()
				.create(0, 0, FIELD_WIDTH, 20, label, (b, value) -> option.setter().accept(this.working, value));
			button.setTooltip(Tooltip.create(Component.translatable("brand_new_world.config." + option.key() + ".tooltip")));
			rows.addChild(button);
		}
	}

	/** Stores valid numbers right away and blocks "Done" while any field is invalid. */
	private void onFieldChanged(EditBox field, IntOption option, String text) {
		boolean valid;
		try {
			int value = Integer.parseInt(text.trim());
			valid = value >= option.min() && value <= option.max();
			if (valid) {
				option.setter().accept(this.working, value);
			}
		} catch (NumberFormatException e) {
			valid = false;
		}

		if (valid) {
			this.invalidFields.remove(field);
		} else if (!this.invalidFields.contains(field)) {
			this.invalidFields.add(field);
		}
		this.updateState();
	}

	/** Colours every field and enables "Done" only when all numbers and ranges are valid. */
	private void updateState() {
		List<EditBox> badRanges = new ArrayList<>();
		for (String[] range : RANGES) {
			IntOption low = this.options.get(range[0]);
			IntOption high = this.options.get(range[1]);
			if (low != null && high != null && low.getter().applyAsInt(this.working) > high.getter().applyAsInt(this.working)) {
				badRanges.add(this.fields.get(range[0]));
				badRanges.add(this.fields.get(range[1]));
			}
		}
		for (EditBox box : this.fields.values()) {
			box.setTextColor(this.invalidFields.contains(box) || badRanges.contains(box) ? ERROR_COLOR : NORMAL_COLOR);
		}
		if (this.doneButton != null) {
			this.doneButton.active = this.invalidFields.isEmpty() && badRanges.isEmpty();
		}
	}

	@Override
	protected void repositionElements() {
		this.scrollArea.setMaxHeight(this.layout.getContentHeight());
		this.scrollArea.setMinHeight(this.layout.getContentHeight());
		this.layout.arrangeElements();
		this.scrollArea.arrangeElements();
		this.scrollArea.setPosition(this.width / 2 - this.scrollArea.getWidth() / 2, this.layout.getHeaderHeight());
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.parent);
	}
}
