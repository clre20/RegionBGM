package clre20.regionBGM.pack;

import org.bukkit.entity.Player;

/** 交給 MCPackHub 合併發送。用介面隔開，沒裝 MCPackHub 時不會載入它的類別。 */
interface PackHubLink {

    /** 開機時告訴 MCPackHub 要等這個插件的材質包。 */
    void expect();

    /** 提交 Java 版 zip 與基岩版 .mcpack（沒有的給 null）。任何執行緒都可以呼叫。 */
    void submit(byte[] java, byte[] bedrock);

    /** 移除提交的材質包。 */
    void withdraw();

    /** 這位玩家是否已載入目前的合併包（主執行緒）。 */
    boolean isLoaded(Player player);
}
