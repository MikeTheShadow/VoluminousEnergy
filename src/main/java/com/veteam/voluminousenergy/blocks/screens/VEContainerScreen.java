package com.veteam.voluminousenergy.blocks.screens;

import com.veteam.voluminousenergy.blocks.containers.VEContainer;
import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;
import com.veteam.voluminousenergy.tools.buttons.VEIOButton;
import com.veteam.voluminousenergy.tools.buttons.ioMenuButton;
import com.veteam.voluminousenergy.tools.buttons.slots.SlotBoolButton;
import com.veteam.voluminousenergy.tools.buttons.slots.SlotDirectionButton;
import com.veteam.voluminousenergy.tools.buttons.tanks.TankBoolButton;
import com.veteam.voluminousenergy.tools.buttons.tanks.TankDirectionButton;
import com.veteam.voluminousenergy.tools.sidemanager.VESlotManager;
import com.veteam.voluminousenergy.util.TankType;
import com.veteam.voluminousenergy.util.TextUtil;
import com.veteam.voluminousenergy.util.VERelationalTank;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.NotNull;

public abstract class VEContainerScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {

    private VETileEntity tileEntity;

    public static final int WHITE_TEXT_COLOUR = 16777215;
    public static final int GREY_TEXT_COLOUR = 0x606060;

    public static final Style WHITE_TEXT_STYLE = Style.EMPTY.withColor(WHITE_TEXT_COLOUR);
    public static final Style GREY_TEXT_STYLE = Style.EMPTY.withColor(GREY_TEXT_COLOUR);

    public VEContainerScreen(T menu, Inventory inventory, Component component) {
        super(menu, inventory, component);
        if (menu instanceof VEContainer VEContainer) {
            this.tileEntity = VEContainer.getTileEntity();
        }
    }

    @Override
    public void extractRenderState(@NotNull GuiGraphicsExtractor matrixStack) {
        super.extractRenderState(matrixStack);
        extractTooltip(matrixStack, matrixStack.mouseX(), matrixStack.mouseY());
    }

    /**
     * Sets the tooltip for the screen's own areas, such as the power bar and tanks. Slot tooltips come
     * from vanilla's slot widgets.
     */
    protected void extractTooltip(GuiGraphicsExtractor matrixStack, int mouseX, int mouseY) {
    }

    @Override
    protected void extractLabels(@NotNull GuiGraphicsExtractor matrixStack) {
        this.renderables.stream().filter(renderable -> renderable instanceof ioMenuButton).forEach(button -> {
            ioMenuButton menuButton = (ioMenuButton) button;
            if (menuButton.isVisible() && menuButton.shouldIOBeOpen()) {
                renderSlotAndTankLabels(matrixStack, matrixStack.mouseX(), matrixStack.mouseY());
            }
        });
    }

    public void renderIOMenu(VETileEntity tileEntity, int menuButtonX, int menuButtonY) {

        // Buttons
        addRenderableWidget(new ioMenuButton(menuButtonX, menuButtonY, buttons -> {

        }));


        int increase = 0;

        for (VESlotManager manager : tileEntity.getSlotManagers()) {
            addRenderableWidget(new SlotBoolButton(manager, (this.width / 2) - 198, this.topPos + (20 * increase), button -> {
            }));

            addRenderableWidget(new SlotDirectionButton(manager, (this.width / 2) - 184, this.topPos + (20 * increase), button -> {
            }));
            increase++;
        }

        for (VERelationalTank tank : tileEntity.getRelationalTanks()) {

            if(tank.getTankType() == TankType.BOTH)
                continue;

            // Input Tank
            addRenderableWidget(new TankBoolButton(tank, (this.width / 2) - 198, this.topPos + (20 * increase), button -> {
                // Do nothing
            }));

            addRenderableWidget(new TankDirectionButton(tank, (this.width / 2) - 184, this.topPos + (20 * increase), button -> {
                // Do nothing
            }));
            increase++;
        }
    }

    public void renderIOMenu(VETileEntity tileEntity) {
        renderIOMenu(tileEntity, 64 + (this.width / 2), this.topPos - 18);
    }

    /**
     * Shows the IO menu button only while the machine can be configured, and closes the IO menu when it
     * cannot, as while a multiblock's structure is incomplete.
     */
    protected void setIOMenuAvailable(boolean available) {
        for (Renderable renderable : this.renderables) {
            if (renderable instanceof ioMenuButton menuButton) {
                menuButton.setVisible(available);
                menuButton.active = available;
                if (!available) {
                    menuButton.setCycled(false);
                }
            } else if (!available && renderable instanceof VEIOButton ioButton) {
                ioButton.toggleRender(false);
            }
        }
    }

    protected void renderSlotAndTankLabels(GuiGraphicsExtractor matrixStack, int mouseX, int mouseY) {
        for (int i = 0; i < this.tileEntity.getSlotManagers().size(); i++) {
            Slot slot = this.menu.getSlot(i);
            TextUtil.renderShadowedText(matrixStack, this.font, (TextUtil.translateString("gui.voluminousenergy.slot_short").copy().append(String.valueOf(i))), slot.x, slot.y, WHITE_TEXT_STYLE);
        }
    }

    /* GuiGraphics matrixStack, int i, int j, int mouseX, int mouseY, float partialTicks old arguments in case you want them back*/
    public void drawIOSideHelper() {

        for (Renderable Renderable : this.renderables) {
            if (Renderable instanceof ioMenuButton) {
                if (((ioMenuButton) Renderable).shouldIOBeOpen()) { // This means IO Should be open
                    this.renderables.forEach(button -> {
                        if (button instanceof VEIOButton) {
                            ((VEIOButton) button).toggleRender(true);
                        }
                    });
                } else {
                    this.renderables.forEach(button -> {
                        if (button instanceof VEIOButton) {
                            ((VEIOButton) button).toggleRender(false);
                        }
                    });
                }
            }
        }
    }

    protected boolean isHovering(Rect2i rect, double x, double y) {
        return this.isHovering(rect.getX(), rect.getY(), rect.getWidth(), rect.getHeight(), x, y);
    }

}
