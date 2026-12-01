package clre20.regionBGM.gui;

import clre20.regionBGM.RegionBGM;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Consumer;

/** 刪除前的確認。 */
public final class ConfirmMenu extends Menu {

    private final String question;
    private final Consumer<Player> onConfirm;
    private final Menu back;

    public ConfirmMenu(RegionBGM plugin, String question, Consumer<Player> onConfirm, Menu back) {
        super(plugin, 3, plugin.messages().get("gui.confirm.title"));
        this.question = question;
        this.onConfirm = onConfirm;
        this.back = back;
    }

    @Override
    protected void build() {
        set(4, icon(Material.PAPER, question, List.of()), null);
        set(11, button(Material.LIME_WOOL, "gui.confirm.confirm"), onConfirm);
        set(15, button(Material.RED_WOOL, "gui.confirm.cancel"), back::open);
    }
}
