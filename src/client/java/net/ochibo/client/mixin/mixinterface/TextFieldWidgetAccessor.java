package net.ochibo.client.mixin.mixinterface;

import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.OrderedText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import java.util.function.BiFunction;

@Mixin(TextFieldWidget.class)
public interface TextFieldWidgetAccessor {
    @Accessor("renderTextProvider")
    BiFunction<String, Integer, OrderedText> getRenderTextProvider();
}