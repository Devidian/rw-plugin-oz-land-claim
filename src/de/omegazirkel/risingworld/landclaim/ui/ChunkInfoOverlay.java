package de.omegazirkel.risingworld.landclaim.ui;

import de.omegazirkel.risingworld.tools.ui.SharedIndicatorManager;
import net.risingworld.api.objects.Player;
import net.risingworld.api.ui.UIElement;
import net.risingworld.api.ui.UILabel;
import net.risingworld.api.ui.UITarget;
import net.risingworld.api.ui.style.DisplayStyle;
import net.risingworld.api.ui.style.Font;
import net.risingworld.api.ui.style.Overflow;
import net.risingworld.api.ui.style.Position;
import net.risingworld.api.ui.style.TextAnchor;
import net.risingworld.api.ui.style.Unit;

public class ChunkInfoOverlay {
    private static final String ZONE_HOST = "tools.ui.zoneIndicatorColumn";
    private final UIElement root = new UIElement();
    private final UIElement icons = new UIElement();
    private final Row heading = new Row(14, 1.0f);
    private final Row primary = new Row(17, 1.5f);
    private final Row timer = new Row(14, 1.0f);
    private final ChunkInfoOverlayState state = new ChunkInfoOverlayState();

    public ChunkInfoOverlay() {
        root.style.position.set(Position.Absolute);
        // HUD-scaled units. Keep the native location line free even when the client hides it.
        root.style.left.set(34, Unit.Pixel);
        root.style.bottom.set(130, Unit.Pixel);
        root.style.width.set(354, Unit.Pixel);
        root.style.height.set(85, Unit.Pixel);
        root.setClickable(false);
        icons.style.position.set(Position.Absolute);
        icons.style.left.set(-28, Unit.Pixel);
        icons.style.top.set(0, Unit.Pixel);
        icons.style.width.set(24, Unit.Pixel);
        heading.label.style.top.set(0, Unit.Pixel);
        primary.label.style.top.set(42, Unit.Pixel);
        timer.label.style.top.set(65, Unit.Pixel);
        root.addChild(heading.label);
        root.addChild(primary.label);
        root.addChild(icons);
        root.addChild(timer.label);
    }

    void update(Player player, String title, String info, String time) {
        heading.update(title);
        primary.update(info);
        timer.update(time);
        if (state.markVisible()) {
            for (Row row : new Row[]{heading, primary, timer}) {
                row.label.setFontColor(LandClaimTheme.color("landClaim.hud.text", 0xFFFFFFFF));
            }
            player.addUIElement(root, UITarget.HUD);
            player.setAttribute(ZONE_HOST, icons);
            SharedIndicatorManager.refresh(player);
        }
    }

    public void hide(Player player) {
        if (state.markHidden()) {
            player.removeUIElement(root);
            if (player.getAttribute(ZONE_HOST) == icons) {
                player.deleteAttribute(ZONE_HOST);
                icons.removeAllChilds();
                if (player.isConnected()) SharedIndicatorManager.refresh(player);
            }
        }
    }

    private static final class Row {
        final UILabel label = new UILabel();
        final ChunkInfoOverlayState state = new ChunkInfoOverlayState();

        Row(int size, float outlineWidth) {
            label.style.position.set(Position.Absolute);
            label.style.width.set(100, Unit.Percent);
            label.style.height.set(size + 6, Unit.Pixel);
            label.style.overflow.set(Overflow.Hidden);
            label.setRichTextEnabled(true);
            label.setFont(Font.DefaultBold);
            label.setFontSize(size);
            label.style.textOutlineColor.set(0x000000E0);
            label.style.textOutlineWidth.set(outlineWidth);
            label.setTextAlign(TextAnchor.MiddleLeft);
            label.setTextWrap(false);
        }

        void update(String text) {
            if (state.updateText(text)) {
                label.style.display.set(text.isEmpty() ? DisplayStyle.None : DisplayStyle.Flex);
                label.setText(text);
            }
        }
    }
}
