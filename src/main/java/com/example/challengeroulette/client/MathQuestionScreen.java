package com.example.challengeroulette.client;

import com.example.challengeroulette.MathAnswerPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class MathQuestionScreen extends Screen {
    private final String question;
    private final int[] options;

    public MathQuestionScreen(String question, int option1, int option2, int option3) {
        super(Component.literal("Ligox - Matematik Sorusu"));
        this.question = question;
        this.options = new int[]{option1, option2, option3};
    }

    @Override
    protected void init() {
        int buttonWidth = 72;
        int gap = 10;
        int total = buttonWidth * 3 + gap * 2;
        int startX = (this.width - total) / 2;
        int y = this.height / 2 + 36;
        for (int i = 0; i < 3; i++) {
            final int choice = i + 1;
            addRenderableWidget(Button.builder(Component.literal(Integer.toString(options[i])), button -> {
                ClientPlayNetworking.send(new MathAnswerPayload(choice));
                onClose();
            }).bounds(startX + i * (buttonWidth + gap), y, buttonWidth, 22).build());
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        int panelW = Math.min(330, this.width - 24);
        int left = (this.width - panelW) / 2;
        int top = this.height / 2 - 60;
        graphics.fill(left, top, left + panelW, top + 90, 0xFF20202B);
        graphics.fill(left, top, left + panelW, top + 3, 0xFFB56BFF);
        String heading = "LIGOX SORUSU";
        graphics.text(this.font, heading, (this.width - this.font.width(heading)) / 2, top + 15, 0xFFB56BFF, true);
        graphics.text(this.font, question, (this.width - this.font.width(question)) / 2, top + 48, 0xFFFFFFFF, true);
    }

    @Override public boolean isPauseScreen() { return false; }
}
