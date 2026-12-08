package me.simplyran.simplymines;

import lombok.Getter;
import me.simplyran.simplymines.actions.ActionRegistry;
import me.simplyran.simplymines.actions.impl.CommandAction;
import me.simplyran.simplymines.actions.impl.EconomyAction;
import me.simplyran.simplymines.actions.impl.ItemDropAction;
import me.simplyran.simplymines.api.SimplyMinesAPI;
import me.simplyran.simplymines.bstats.Metrics;
import me.simplyran.simplymines.commands.MainCommand;
import me.simplyran.simplymines.commands.MainCommandTabComplete;
import me.simplyran.simplymines.database.DatabaseFactory;
import me.simplyran.simplymines.database.IDatabase;
import me.simplyran.simplymines.database.MineSerializer;
import me.simplyran.simplymines.listeners.BlockBreakListener;
import me.simplyran.simplymines.listeners.BlockDropItemListener;
import me.simplyran.simplymines.listeners.ChatInputListener;
import me.simplyran.simplymines.listeners.SelectionListener;
import me.simplyran.simplymines.listeners.ServerLoadListener;
import me.simplyran.simplymines.listeners.UpdateNotifyListener;
import me.simplyran.simplymines.managers.*;
import me.simplyran.simplymines.mining.MiningModule;
import me.simplyran.simplymines.placeholders.MinePlaceholder;
import me.simplyran.simplymines.updater.UpdateChecker;
import me.simplyran.simplymines.requirements.mine.MineRequirementRegistry;
import me.simplyran.simplymines.requirements.mine.impl.EfficiencyMineRequirement;
import me.simplyran.simplymines.requirements.mine.impl.AttributeMineRequirement;
import me.simplyran.simplymines.requirements.mine.impl.EnchantmentMineRequirement;
import me.simplyran.simplymines.requirements.mine.impl.PermissionMineRequirement;
import me.simplyran.simplymines.requirements.reset.ResetRequirementRegistry;
import me.simplyran.simplymines.requirements.reset.impl.PercentResetRequirement;
import me.simplyran.simplymines.requirements.reset.impl.TimeResetRequirement;
import me.simplyran.simplymines.smelting.SmeltRegistry;
import me.simplyran.simplymines.workload.WorkloadRunnable;
import net.milkbowl.vault.economy.Economy;
import me.simplyran.simplymines.objects.BasicMine;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Nullable;

import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class SimplyMines extends JavaPlugin {

    private WorkloadRunnable workloadRunnable;
    private RunnableManager runnableManager;
    private ActionBarManager actionBarManager;
    private MineManager mineManager;
    private GuiManager guiManager;
    private SelectionManager selectionManager;
    private ConfigManager configManager;
    private UpdateChecker updateChecker;
    private MiningModule miningModule;
    private static Economy economy;

    @Getter private static boolean ITEMSADDER_LOADED = false;

    @Getter private static boolean NEXO_LOADED = false;

    @Getter private static boolean CRAFTENGINE_LOADED = false;


    private int workloadTaskID;
    private int runnableManagerTaskID;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        if (getEconomy() == null) {
            getLogger().info("No Vault economy found yet. Economy actions start working once one registers.");
        }

        checkLoadedTextureManagers();
        //Loading first requirements
        loadMineRequirements();
        loadResetRequirements();
        loadActions();


        //Creating ConfigManager
        this.configManager = new ConfigManager(this);

        SmeltRegistry.init(configManager);
        SmeltRegistry.rebuild();

        //Creating UpdateChecker
        this.updateChecker = new UpdateChecker(this);

        //Creating WorkloadRunnable
        this.workloadRunnable = new WorkloadRunnable(configManager);

        //Creating the database backend and injecting it into the MineManager
        MineSerializer mineSerializer = new MineSerializer(workloadRunnable, configManager, getLogger());
        IDatabase database = DatabaseFactory.create(this, mineSerializer);

        //Creating MineManager - depending on the database
        this.mineManager = new MineManager(this, mineSerializer, database);


        //Custom Mining, tool stats, regeneration and Mining Spread
        this.miningModule = new MiningModule(this, configManager, mineManager, workloadRunnable);

        //Creating GUIManager
        this.guiManager = new GuiManager(configManager,this, mineManager, miningModule);


        //Creating RunnableManager - depending on mineManager
        this.runnableManager = new RunnableManager(mineManager, configManager);

        //Creating ActionBarManager - depending on mineManager
        this.actionBarManager = new ActionBarManager(this, mineManager, configManager);

        //Creating SelectingManager
        this.selectionManager = new SelectionManager();

        //Register the API
        new SimplyMinesAPI(mineManager, selectionManager, configManager, miningModule);




        //Scheduling the workload runnable
        this.workloadTaskID = this.getServer().getScheduler()
                .scheduleSyncRepeatingTask(this, workloadRunnable, 0, 1);

        //Scheduling the runnable manager - 5 sec delay to give other plugins to register Requirements
        this.runnableManagerTaskID = this.getServer().getScheduler()
                .scheduleSyncRepeatingTask(this, runnableManager, 5 * 20, 20);


        //Scheduling the action bar shown inside mines
        actionBarManager.start();

        //Mining sessions, the Custom Mining zone tracker and regeneration
        miningModule.start();

        loadPlaceholders();
        registerListeners();
        registerCommands();

        registerBStats();

        updateChecker.checkAsync();
    }

    private void loadPlaceholders(){
        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new MinePlaceholder(mineManager, miningModule).register();
        }
    }

    private void checkLoadedTextureManagers(){
        if (this.getServer().getPluginManager().getPlugin("ItemsAdder") != null) {
            ITEMSADDER_LOADED = true;
        }
        if (this.getServer().getPluginManager().getPlugin("Nexo") != null) {
            NEXO_LOADED = true;
        }
        if (this.getServer().getPluginManager().getPlugin("CraftEngine") != null) {
            CRAFTENGINE_LOADED = true;
        }
    }

    @Override
    public void onDisable() {
        getServer().getScheduler().cancelTask(workloadTaskID);
        getServer().getScheduler().cancelTask(runnableManagerTaskID);
        if (actionBarManager != null) actionBarManager.stop();
        if (guiManager != null) guiManager.shutdown();
        //Gives every player their normal break speed back and hides progress bars.
        if (miningModule != null) miningModule.stop();

        getLogger().info("Saving All Mines...");
        //Drains pending async saves, saves everything sync, then closes the database.
        if (mineManager != null) mineManager.shutdown();
        SmeltRegistry.clear();
    }

    private void registerBStats(){
        int pluginId = 32650;
        Metrics metrics = new Metrics(this, pluginId);
        metrics.addCustomChart(new Metrics.SingleLineChart("active_mines",
                () -> (int) mineManager.getMines().stream().filter(BasicMine::isEnabled).count()));
        metrics.addCustomChart(new Metrics.SingleLineChart("total_mines", () -> mineManager.getMines().size()));
        metrics.addCustomChart(new Metrics.SimplePie("texture_plugin", this::texturePlugins));
    }

    private String texturePlugins() {
        String plugins = Stream.of("Nexo", "ItemsAdder", "CraftEngine")
                .filter(name -> getServer().getPluginManager().isPluginEnabled(name))
                .collect(Collectors.joining(" + "));
        return plugins.isEmpty() ? "None" : plugins;
    }

    private void loadActions(){
        ActionRegistry.register(
                ItemDropAction.NAME,
                ItemDropAction::deserialize
        );

        ActionRegistry.register(
                CommandAction.NAME,
                CommandAction::deserialize
        );

        ActionRegistry.register(
                EconomyAction.NAME,
                EconomyAction::deserialize
        );
    }

    private void loadMineRequirements(){
        MineRequirementRegistry.register(
                EfficiencyMineRequirement.NAME,
                EfficiencyMineRequirement::deserialize
        );

        MineRequirementRegistry.register(
                EnchantmentMineRequirement.NAME,
                EnchantmentMineRequirement::deserialize
        );

        MineRequirementRegistry.register(
                AttributeMineRequirement.NAME,
                AttributeMineRequirement::deserialize
        );

        MineRequirementRegistry.register(
                PermissionMineRequirement.NAME,
                PermissionMineRequirement::deserialize
        );
    }

    private void loadResetRequirements(){
        ResetRequirementRegistry.register(
                TimeResetRequirement.NAME,
                TimeResetRequirement::deserialize
        );
        ResetRequirementRegistry.register(
                PercentResetRequirement.NAME,
                PercentResetRequirement::deserialize
        );
    }



    private void registerListeners(){
        getServer().getPluginManager().registerEvents(
                new ChatInputListener(this), this);

        getServer().getPluginManager().registerEvents(
                new SelectionListener(selectionManager, configManager),
                this);

        getServer().getPluginManager().registerEvents(
                new BlockBreakListener(mineManager, this),
                this
        );

        getServer().getPluginManager().registerEvents(
                new BlockDropItemListener(mineManager),
                this
        );

        getServer().getPluginManager().registerEvents(
                new ServerLoadListener(this, mineManager),
                this
        );

        getServer().getPluginManager().registerEvents(
                new UpdateNotifyListener(updateChecker, configManager),
                this
        );
    }

    private void registerCommands(){

        MainCommand mainCommand = new MainCommand(mineManager,
                guiManager,
                workloadRunnable,
                selectionManager,
                configManager,
                this,
                updateChecker,
                miningModule);

        PluginCommand simplyminesCommand = this.getCommand("sm");
        if (simplyminesCommand == null){
            getLogger().severe("No main command named 'sm' found in plugin.yml, could not load commands!");
            return;
        }
        simplyminesCommand.setExecutor(mainCommand);
        simplyminesCommand.setTabCompleter(new MainCommandTabComplete(mainCommand.getSubCommands()));
    }

    /** The Vault economy, looked up again until one is registered so late-loading economy plugins work. */
    @Nullable
    public static Economy getEconomy() {
        if (economy == null && Bukkit.getPluginManager().getPlugin("Vault") != null) {
            RegisteredServiceProvider<Economy> rsp = Bukkit.getServicesManager().getRegistration(Economy.class);
            if (rsp != null) economy = rsp.getProvider();
        }
        return economy;
    }


}
