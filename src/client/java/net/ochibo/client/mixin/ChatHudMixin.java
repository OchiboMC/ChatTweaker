package net.ochibo.client.mixin;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.client.gui.hud.MessageIndicator;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.message.MessageSignatureData;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.ochibo.client.mixin.mixinterface.ChatHudAccessor;
import net.ochibo.client.interfaces.ChatHudMixinExtension;
import net.ochibo.custom.ModPackets;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

import java.util.*;

import static net.ochibo.client.ChatSelectionManager.*;

@Mixin(ChatHud.class)
public abstract class ChatHudMixin implements ChatHudMixinExtension {

    @Shadow @Nullable
    public abstract Style getTextStyleAt(double x, double y);
    @Shadow @Final
    private List<ChatHudLine.Visible> visibleMessages;
    @Shadow @Final
    private List<ChatHudLine> messages;
    @Shadow
    protected abstract void refresh();
    @Shadow @Final
    private MinecraftClient client;

    @Unique
    private final Set<Integer> myMessageTicks = new HashSet<>();

    @Inject(method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V", at = @At("TAIL"))
    private void onAddMessage(Text message, MessageSignatureData signature, MessageIndicator indicator, CallbackInfo ci) {
        if (client.player == null) return;
        if (message.getString().contains("<" + client.player.getName().getString() + ">")) {
            int tick = messages.get(0).creationTick();
            myMessageTicks.add(tick);
        }
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void onRenderStart(DrawContext context, int currentTick, int mouseX, int mouseY, CallbackInfo ci) {
        if (((ChatHudAccessor) this).invokeIsChatHidden() || !((ChatHudAccessor) this).invokeIsChatFocused()) {
            clearSelection();
        }
        hoveredIndex = -1;
    }

    @Inject(
            method = "render",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;fill(IIIII)V", ordinal = 0),
            locals = LocalCapture.CAPTURE_FAILSOFT
    )
    private void onRenderBackgroundPanel(
            DrawContext context, int currentTick, int mouseX, int mouseY, CallbackInfo ci,
            int i, int j, boolean bl, float f, int k, int l, int m, int n, double d, double e,
            double g, int o, int p, int q, int r, int s, ChatHudLine.Visible visible, int t,
            double h, int u, int v, int w, int x, int y) {

        int a = m - r * o;

        if (n != -1 && n < this.visibleMessages.size()) {
            int hoveredTime = this.visibleMessages.get(n).addedTime();
            if (visible.addedTime() == hoveredTime) {
                context.fill(-4, a - o, k + 4 + 4, a, 0x55FFFFFF);
            }
            if (s == n) {
                hoveredIndex = n;
            }
        }

        if (selectedIndex != -1 && selectedIndex < this.visibleMessages.size()) {
            int selectedTime = this.visibleMessages.get(selectedIndex).addedTime();
            if (visible.addedTime() == selectedTime) {
                context.fill(-4, a - o, k + 4 + 4, a, 0xCCFFFFFF);
            }
        }
    }

    @Inject(
            method = "mouseClicked",
            at = @At("HEAD"),
            cancellable = true
    )
    private void onChatClicked(double mouseX, double mouseY, CallbackInfoReturnable<Boolean> cir) {
        if (hoveredIndex != -1) {
            Style style = this.getTextStyleAt(mouseX, mouseY);
            if (style != null && style.getClickEvent() != null) {
                return;
            }
            selectedIndex = hoveredIndex;
            lastClickedTick = Objects.requireNonNull(client.world).getTime();
            cir.setReturnValue(true);
        }
    }

    @Override
    public void chatTweaker$retractMessageAtIndex(int index) {
        if (index < 0 || index >= this.visibleMessages.size()) return;
        if (client.player == null) return;

        int addedTime = this.visibleMessages.get(index).addedTime();

        ChatHudLine targetLine = null;
        for (ChatHudLine line : this.messages) {
            if (line.creationTick() == addedTime) {
                targetLine = line;
                break;
            }
        }
        if (targetLine == null) return;
        if (!myMessageTicks.contains(targetLine.creationTick())) return;

        int creationTick = targetLine.creationTick();
        String msgContent = targetLine.content().getString();
        MessageSignatureData signature = targetLine.signature();

        int contentIndex = 0;
        for (ChatHudLine line : this.messages) {
            if (line.creationTick() == creationTick) break;
            if (line.content().getString().equals(msgContent)) contentIndex++;
        }

        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeInt(contentIndex);
        buf.writeBoolean(signature != null);
        if (signature != null) {
            MessageSignatureData.write(buf, signature);
        }
        buf.writeString(msgContent);

        ClientPlayNetworking.send(ModPackets.RETRACT_MESSAGE_ID, buf);

        String myName = client.player.getName().getString();
        applyRetraction(creationTick, myName);
    }

    @Override
    public void chatTweaker$retractMessageBySig(int contentIndex, MessageSignatureData signature, String msgContent, String senderName) {
        if(senderName.equals(Objects.requireNonNull(client.player).getName().getString()))return;
        int targetTick = -1;

        if (signature != null) {
            for (ChatHudLine line : this.messages) {
                if (line.signature() != null && Arrays.equals(line.signature().data(), signature.data())) {
                    targetTick = line.creationTick();
                    break;
                }
            }
        }

        if (targetTick == -1) {
            int count = 0;
            for (ChatHudLine line : this.messages) {
                if (line.content().getString().equals(msgContent)) {
                    if (count == contentIndex) {
                        targetTick = line.creationTick();
                        break;
                    }
                    count++;
                }
            }
        }

        if (targetTick == -1) return;
        applyRetraction(targetTick, senderName);
    }

    @Unique
    private void applyRetraction(int creationTick, String senderName) {
        Text retractedText = Text.translatable("chat.chattweaker.retracted", senderName)
                .formatted(Formatting.GRAY, Formatting.ITALIC);

        boolean replacedVisible = false;
        for (int i = 0; i < this.visibleMessages.size(); i++) {
            if (this.visibleMessages.get(i).addedTime() == creationTick) {
                if (!replacedVisible) {
                    this.visibleMessages.set(i, new ChatHudLine.Visible(creationTick, retractedText.asOrderedText(), null, false));
                    replacedVisible = true;
                } else {
                    this.visibleMessages.remove(i);
                    i--;
                }
            }
        }
        for (int i = 0; i < this.messages.size(); i++) {
            if (this.messages.get(i).creationTick() == creationTick) {
                this.messages.set(i, new ChatHudLine(creationTick, retractedText, null, null));
            }
        }
        this.refresh();
    }
}