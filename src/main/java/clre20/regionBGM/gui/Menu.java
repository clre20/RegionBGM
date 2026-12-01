package clre20.regionBGM.gui;

import clre20.regionBGM.RegionBGM;
import clre20.regionBGM.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 箱子介面的基底：每一格可以設定圖示和左鍵點擊後的動作。
 *
 * <p>插件簽署：Inventory 的持有者是這個類別（綁定插件實例，可用 {@link #getPlugin()} 取得），
 * 每個圖示也都寫入 PersistentDataContainer 標籤 {@code regionbgm:gui}（值為介面類型），其他插件可以藉此辨識介面來源。</p>
 */
public abstract class Menu implements InventoryHolder {

    public static final String SIGNATURE_KEY = "gui";

    protected final RegionBGM plugin;
    private final NamespacedKey signature;
    private final int size;
    private final String title;
    private Inventory inventory;
    private final Map<Integer, Consumer<Player>> actions = new HashMap<>();

    protected Menu(RegionBGM plugin, int rows, String title) {
        this.plugin = plugin;
        this.signature = new NamespacedKey(plugin, SIGNATURE_KEY);
        this.size = rows * 9;
        this.title = title;
    }

    /** 這個介面所屬的插件。 */
    public Plugin getPlugin() {
        return plugin;
    }

    @Override
    public Inventory getInventory() {
        if (inventory == null) {
            inventory = Bukkit.createInventory(this, size, Text.color(title));
        }
        return inventory;
    }

    /** 畫出內容；每次開啟或重新整理都會呼叫。 */
    protected abstract void build();

    public void open(Player player) {
        redraw();
        player.openInventory(getInventory());
    }

    public void redraw() {
        Inventory inv = getInventory();
        inv.clear();
        actions.clear();
        build();
        fill();
    }

    void click(int slot, Player player) {
        Consumer<Player> action = actions.get(slot);
        if (action != null) {
            action.accept(player);
        }
    }

    protected void set(int slot, ItemStack icon, Consumer<Player> action) {
        getInventory().setItem(slot, sign(icon));
        if (action != null) {
            actions.put(slot, action);
        } else {
            actions.remove(slot);
        }
    }

    private void fill() {
        ItemStack pane = sign(icon(Material.GRAY_STAINED_GLASS_PANE, " ", List.of()));
        Inventory inv = getInventory();
        for (int i = size - 9; i < size; i++) {
            if (inv.getItem(i) == null) {
                inv.setItem(i, pane);
            }
        }
    }

    private ItemStack sign(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(signature, PersistentDataType.STRING, getClass().getSimpleName());
            item.setItemMeta(meta);
        }
        return item;
    }

    // ------------------------------------------------------------ 文字與圖示

    protected String text(String key, Object... vars) {
        return plugin.messages().get(key, vars);
    }

    protected List<String> lines(String key, Object... vars) {
        return plugin.messages().list(key, vars);
    }

    /** 用 messages.yml 的 &lt;key&gt;.name 與 &lt;key&gt;.lore 做圖示。 */
    protected ItemStack button(Material material, String key, Object... vars) {
        return icon(material, text(key + ".name", vars), lines(key + ".lore", vars));
    }

    public static ItemStack icon(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Text.item(name));
        meta.lore(Text.itemLines(lore));
        try {
            meta.addItemFlags(ItemFlag.values());
        } catch (Throwable ignored) {
            // 舊版沒有某些旗標
        }
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack glow(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        meta.setEnchantmentGlintOverride(true);
        item.setItemMeta(meta);
        return item;
    }

    protected static List<String> concat(List<String> a, List<String> b) {
        List<String> out = new ArrayList<>(a);
        out.addAll(b);
        return out;
    }

    /** 每次點擊都重新確認權限（權限可能在介面開著時被拿掉）。 */
    protected boolean allowed(Player p) {
        if (p.hasPermission("regionbgm.admin")) {
            return true;
        }
        p.closeInventory();
        plugin.messages().send(p, "no-permission");
        return false;
    }

    /** 在聊天室輸入文字：先關閉介面，輸入完（或取消）再回到 back。 */
    protected void ask(Player p, String promptKey, Consumer<String> onInput, Menu back, Object... vars) {
        p.closeInventory();
        plugin.messages().send(p, promptKey, vars);
        plugin.messages().send(p, "input.cancel-hint", "word", plugin.config().cancelWord());
        plugin.chat().ask(p, input -> {
            if (!p.hasPermission("regionbgm.admin")) {
                return;
            }
            onInput.accept(input);
            back.open(p);
        }, () -> {
            if (p.hasPermission("regionbgm.admin")) {
                back.open(p);
            }
        });
    }
}
