package com.eidmon;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.text.Text;

public class ModMenuIntegration implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> {
            EidMonConfig config = EidMonConfig.INSTANCE;

            ConfigBuilder builder = ConfigBuilder.create()
                    .setParentScreen(parent)
                    .setTitle(Text.translatable("eidmon.config.title"));

            ConfigEntryBuilder entryBuilder = builder.entryBuilder();

            ConfigCategory general = builder.getOrCreateCategory(
                    Text.translatable("eidmon.config.category.general"));

            general.addEntry(entryBuilder
                    .startBooleanToggle(
                            Text.translatable("eidmon.config.enabled"),
                            config.enabled)
                    .setDefaultValue(true)
                    .setTooltip(Text.translatable("eidmon.config.enabled.tooltip"))
                    .setSaveConsumer(value -> config.enabled = value)
                    .build()
            );

            general.addEntry(entryBuilder
                    .startBooleanToggle(
                            Text.translatable("eidmon.config.hud_enabled"),
                            config.hudEnabled)
                    .setDefaultValue(true)
                    .setTooltip(Text.translatable("eidmon.config.hud_enabled.tooltip"))
                    .setSaveConsumer(value -> config.hudEnabled = value)
                    .build()
            );

            ConfigCategory trigger = builder.getOrCreateCategory(
                    Text.translatable("eidmon.config.category.trigger"));

            trigger.addEntry(entryBuilder
                    .startIntField(
                            Text.translatable("eidmon.config.threshold"),
                            config.threshold)
                    .setDefaultValue(0)
                    .setTooltip(Text.translatable("eidmon.config.threshold.tooltip"))
                    .setSaveConsumer(value -> config.threshold = value)
                    .build()
            );

            ConfigCategory alerts = builder.getOrCreateCategory(
                    Text.translatable("eidmon.config.category.alerts"));

            alerts.addEntry(entryBuilder
                    .startIntField(
                            Text.translatable("eidmon.config.alert_distance"),
                            config.alertDistance)
                    .setDefaultValue(1_000_000)
                    .setTooltip(Text.translatable("eidmon.config.alert_distance.tooltip"))
                    .setSaveConsumer(value -> config.alertDistance = value)
                    .build()
            );

            alerts.addEntry(entryBuilder
                    .startIntField(
                            Text.translatable("eidmon.config.warning_distance"),
                            config.warningDistance)
                    .setDefaultValue(10_000)
                    .setTooltip(Text.translatable("eidmon.config.warning_distance.tooltip"))
                    .setSaveConsumer(value -> config.warningDistance = value)
                    .build()
            );

            builder.setSavingRunnable(config::save);

            return builder.build();
        };
    }
}
