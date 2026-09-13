package me.pulsi_.bankplus;

import me.pulsi_.bankplus.bankSystem.BankRegistry;
import me.pulsi_.bankplus.interest.BPInterest;
import me.pulsi_.bankplus.logSystem.BPLogUtils;
import me.pulsi_.bankplus.managers.BPAFK;
import me.pulsi_.bankplus.managers.BPConfigs;
import me.pulsi_.bankplus.managers.BPData;
import me.pulsi_.bankplus.mySQL.BPSQL;
import me.pulsi_.bankplus.placeholders.BPPlaceholders;
import me.pulsi_.bankplus.utils.BPLogger;
import me.pulsi_.bankplus.utils.BPVersions;
import me.pulsi_.bankplus.utils.texts.BPChat;
import me.pulsi_.bankplus.values.ConfigValues;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.permission.Permission;
import org.bukkit.Bukkit;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URL;
import java.net.URLConnection;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class BankPlus extends JavaPlugin {

    public static final String actualVersion = "7.3-Beta";
    private static final String GITHUB_REPO = "youpl/Bank-Plus";
    private static final String GITHUB_RELEASES_URL = "https://github.com/" + GITHUB_REPO + "/releases";

    private static int serverVersionInt;
    private static String serverVersion;
    private static BankPlus INSTANCE;

    private final BPLogUtils bpLogUtils = new BPLogUtils();
    private final BankRegistry bankRegistry = new BankRegistry();
    private final BPSQL sql = new BPSQL();

    private Economy vaultEconomy = null;
    private Permission perms = null;

    private BPPlaceholders bpPlaceholders;
    private BPConfigs bpConfigs;
    private BPData bpData;
    private BPAFK BPAfk;
    private BPInterest interest;

    private boolean isPlaceholderApiHooked = false, isEssentialsXHooked = false, isCmiHooked = false, isUpdated;

    private int tries = 1;

    @Override
    public void onEnable() {
        INSTANCE = this;

        PluginManager plManager = Bukkit.getPluginManager();
        if (plManager.getPlugin("Vault") == null) {
            BPLogger.log("");
            BPLogger.log("&cCannot load " + BPChat.prefix + "&c, Vault is not installed!");
            BPLogger.log("&cPlease download it in order to use this plugin!");
            BPLogger.log("");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        if (!setupEconomy()) {
            if (tries < 4) {
                BPLogger.warn(
                        "BankPlus didn't find any economy plugin on this server! The plugin will re-search in 2 seconds! ("
                                + tries + " try)");
                Bukkit.getScheduler().runTaskLater(this, this::onEnable, 40);
                tries++;
                return;
            }
            BPLogger.log("");
            BPLogger.log("&cCannot load " + BPChat.prefix + "&c, No economy plugin found!");
            BPLogger.log("&cPlease download an economy plugin to use BankPlus!");
            BPLogger.log("");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        serverVersion = getServer().getVersion();

        int index = serverVersion.lastIndexOf("MC:");
        String version = serverVersion.substring(index, serverVersion.length() - 1);

        int number;
        try {
            number = Integer.parseInt(version.split("\\.")[1]);
        } catch (NumberFormatException e) {
            BPLogger.error("Failed to identify server version, contact the developer if the issue persist!");
            number = -1;
        }

        serverVersionInt = number;

        this.bpConfigs = new BPConfigs(this);
        this.bpData = new BPData(this);
        this.BPAfk = new BPAFK(this);
        this.interest = new BPInterest(this);

        if (!BPConfigs.isUpdated()) {
            BPVersions.renameInterestMoneyGiveToRate();
            BPVersions.convertPlayerFilesToNewStyle();
            BPVersions.changeBankUpgradesSection();
        }

        RegisteredServiceProvider<Permission> rsp = getServer().getServicesManager().getRegistration(Permission.class);
        if (rsp != null)
            perms = rsp.getProvider();

        bpData.setupPlugin();

        if (plManager.getPlugin("PlaceholderAPI") != null) {
            BPLogger.info("Hooked into PlaceholderAPI!");
            bpPlaceholders = new BPPlaceholders();
            bpPlaceholders.registerPlaceholders();
            bpPlaceholders.register();
            isPlaceholderApiHooked = true;
        }
        if (plManager.getPlugin("Essentials") != null) {
            BPLogger.info("Hooked into Essentials!");
            isEssentialsXHooked = true;
        }
        if (plManager.getPlugin("CMI") != null) {
            BPLogger.info("Hooked into CMI!");
            isCmiHooked = true;
        }

        if (ConfigValues.isUpdateCheckerEnabled())
            Bukkit.getScheduler().runTaskTimerAsynchronously(this, () -> isUpdated = isPluginUpdated(), 0,
                    (8 * 1200) * 60 /* 8 hours */);
    }

    @Override
    public void onDisable() {
        bpData.shutdownPlugin();
    }

    public static BankPlus INSTANCE() {
        return INSTANCE;
    }

    public static String getServerVersion() {
        return serverVersion;
    }

    public static int getServerVersionInt() {
        return serverVersionInt;
    }

    public static String getGitHubReleasesUrl() {
        return GITHUB_RELEASES_URL;
    }

    public BankRegistry getBankRegistry() {
        return bankRegistry;
    }

    public Economy getVaultEconomy() {
        return vaultEconomy;
    }

    public Permission getPermissions() {
        return perms;
    }

    public boolean isPlaceholderApiHooked() {
        return isPlaceholderApiHooked;
    }

    public boolean isEssentialsXHooked() {
        return isEssentialsXHooked;
    }

    public boolean isCmiHooked() {
        return isCmiHooked;
    }

    public boolean isUpdated() {
        return isUpdated;
    }

    public BPLogUtils getBpLogUtils() {
        return bpLogUtils;
    }

    public BPConfigs getConfigs() {
        return bpConfigs;
    }

    public BPData getDataManager() {
        return bpData;
    }

    public BPAFK getAfkManager() {
        return BPAfk;
    }

    public BPInterest getInterest() {
        return interest;
    }

    public BPPlaceholders getBpPlaceholders() {
        return bpPlaceholders;
    }

    public BPSQL getMySql() {
        return sql;
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null)
            return false;
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null)
            return false;
        vaultEconomy = rsp.getProvider();
        return true;
    }

    private boolean isPluginUpdated() {
        String version = getDescription().getVersion();
        String newVersion = version;
        boolean updated = true;
        try {
            URLConnection connection = new URL("https://api.github.com/repos/" + GITHUB_REPO + "/releases?per_page=1")
                    .openConnection();
            connection.setRequestProperty("User-Agent", "BankPlus-UpdateChecker");
            String response = new BufferedReader(new InputStreamReader(connection.getInputStream()))
                    .lines().collect(Collectors.joining("\n"));

            Matcher matcher = Pattern.compile("\"tag_name\"\\s*:\\s*\"v?([^\"]+)\"").matcher(response);
            if (matcher.find()) newVersion = matcher.group(1);

            updated = isCurrentVersionAtLeast(version, newVersion);
        } catch (Exception e) {
            BPLogger.error(e, "Could not check for updates!");
        }

        if ((version.toLowerCase().contains("-alpha") || version.toLowerCase().contains("-beta")) && !ConfigValues.isSilentInfoMessages())
            BPLogger.info(
                    "You are using a beta version of the plugin, please report any bug or problem found on GitHub!");

        if (!ConfigValues.isSilentInfoMessages()) {
            if (updated)
                BPLogger.info("The plugin is updated!");
            else {
                BPLogger.info("New version of the plugin available! (v" + newVersion + ").");
                BPLogger.info("Please download the latest version here: " + GITHUB_RELEASES_URL + ".");
            }
        }
        return updated;
    }

    /**
     * Compares release names such as 7.1-Beta without reporting an older GitHub
     * release as an update. A stable release is newer than a pre-release with
     * the same numeric version.
     */
    private boolean isCurrentVersionAtLeast(String currentVersion, String latestVersion) {
        String[] currentParts = normalizeVersion(currentVersion).split("-", 2);
        String[] latestParts = normalizeVersion(latestVersion).split("-", 2);

        String[] currentNumbers = currentParts[0].split("\\.");
        String[] latestNumbers = latestParts[0].split("\\.");
        int length = Math.max(currentNumbers.length, latestNumbers.length);

        try {
            for (int i = 0; i < length; i++) {
                int current = i < currentNumbers.length ? Integer.parseInt(currentNumbers[i]) : 0;
                int latest = i < latestNumbers.length ? Integer.parseInt(latestNumbers[i]) : 0;
                if (current != latest) return current > latest;
            }
        } catch (NumberFormatException ignored) {
            return currentVersion.equalsIgnoreCase(latestVersion);
        }

        boolean currentIsPreRelease = currentParts.length > 1;
        boolean latestIsPreRelease = latestParts.length > 1;
        if (currentIsPreRelease != latestIsPreRelease) return !currentIsPreRelease;
        if (!currentIsPreRelease) return true;

        return currentParts[1].compareToIgnoreCase(latestParts[1]) >= 0;
    }

    private String normalizeVersion(String version) {
        String normalized = version.trim();
        return normalized.regionMatches(true, 0, "v", 0, 1) ? normalized.substring(1) : normalized;
    }
}
