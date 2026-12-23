package net.conczin.immersive_paintings.client.gui.widgets;

import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

public class PercentageSliderWidget extends ExtendedSliderWidget<Double> {
    public PercentageSliderWidget(int x, int y, int width, int height, String text, double value, Consumer<Double> onApplyValue) {
        this(x, y, width, height, text, value, 0, 1, onApplyValue);
    }

    public PercentageSliderWidget(int x, int y, int width, int height, String text, double value, double min, double max, Consumer<Double> onApplyValue) {
        super(x, y, width, height, text, (value - min) / (max - min), min, max, onApplyValue);
        updateMessage();
    }

    @Override
    protected void updateMessage() {
        setMessage(Component.translatable(text, Math.round(getValue() * 100)));
    }

    @Override
    Double getValue() {
        return (int)((value * (max - min) + min) * 100.0 + 0.5) / 100.0;
    }
}
