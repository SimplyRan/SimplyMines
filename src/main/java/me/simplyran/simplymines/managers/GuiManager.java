package me.simplyran.simplymines.managers;

import lombok.Getter;
import me.simplyran.simplymines.SimplyMines;
import me.simplyran.simplymines.gui.MenuCommonText;
import me.simplyran.simplymines.gui.MenuServices;
import me.simplyran.simplymines.gui.MiningMenuText;
import me.simplyran.simplymines.gui.frontend.LegacyFrontend;
import me.simplyran.simplymines.gui.frontend.MenuRouter;
import me.simplyran.simplymines.gui.menus.mining.*;
import me.simplyran.simplymines.mining.MiningModule;
import me.simplyran.simplymines.gui.buttons.ToggleButton;
import me.simplyran.simplymines.gui.menus.*;
import me.simplyran.simplymines.gui.menus.actions.*;
import me.simplyran.simplymines.gui.menus.blocks.*;
import me.simplyran.simplymines.gui.menus.requirements.*;
import me.simplyran.simplymines.gui.menus.settings.*;

@Getter
public class GuiManager {

    private final MainMenuGUI mainMenuGUI;
    private final MineEditorGUI mineEditorGUI;
    private final MineTeleportGUI mineTeleportGUI;
    private final MineSettingsGUI mineSettingsGUI;
    private final ResetSettingsGUI resetSettingsGUI;
    private final WarnSettingsGUI warnSettingsGUI;
    private final WarnDistanceGUI warnDistanceGUI;
    private final WarnSecondsGUI warnSecondsGUI;
    private final BlocksGUI blocksGUI;
    private final EditBlockGUI editBlockGUI;
    private final ResetTimeGUI resetTimeGUI;
    private final ResetPercentageGUI resetPercentageGUI;
    private final MinEfficiencyGUI minEfficiencyGUI;
    private final MinEnchantmentsGUI minEnchantmentsGUI;
    private final AddEnchantmentGUI addEnchantmentGUI;
    private final MinAttributesGUI minAttributesGUI;
    private final AddAttributeGUI addAttributeGUI;
    private final EditAttributeGUI editAttributeGUI;
    private final ResetRequirementsGUI resetRequirementsGUI;
    private final MineRequirementsGUI mineRequirementsGUI;
    private final AddResetRequirementGUI addResetRequirementGUI;
    private final AddMineRequirementGUI addMineRequirementGUI;
    private final PermissionRequirementGUI permissionRequirementGUI;
    private final BlockOptionsGUI blockOptionsGUI;
    private final BlockActionsGUI blockActionsGUI;
    private final AddBlockActionGUI addBlockActionGUI;
    private final EditItemDropActionGUI editItemDropActionGUI;
    private final EditCommandActionGUI editCommandActionGUI;
    private final EditEconomyActionGUI editEconomyActionGUI;
    private final BlockProfileGUI blockProfileGUI;
    private final BlockRegenGUI blockRegenGUI;
    private final BlockSpreadGUI blockSpreadGUI;
    private final DropSimulatorGUI dropSimulatorGUI;
    private final ExtraDropsGUI extraDropsGUI;
    private final MineMiningOverviewGUI mineMiningOverviewGUI;
    private final MineRegenStatusGUI mineRegenStatusGUI;
    private final MiningSettingsGUI miningSettingsGUI;
    private final ModifiersGUI modifiersGUI;
    private final GlobalProfilesGUI globalProfilesGUI;
    private final DefaultToolsGUI defaultToolsGUI;
    private final ToolStatsGUI toolStatsGUI;
    private final PlayerStatsGUI playerStatsGUI;
    private final MenuRouter menus;

    public GuiManager(ConfigManager configManager, SimplyMines plugin, MineManager mineManager, MiningModule mining) {
        MenuCommonText.register(configManager);
        ToggleButton.register(configManager);
        MiningMenuText.register(configManager);

        MenuServices services = new MenuServices(configManager, plugin, mineManager, this, mining);

        this.mainMenuGUI = new MainMenuGUI(services);
        this.mineEditorGUI = new MineEditorGUI(services);
        this.mineTeleportGUI = new MineTeleportGUI(services);
        this.mineSettingsGUI = new MineSettingsGUI(services);
        this.resetSettingsGUI = new ResetSettingsGUI(services);
        this.warnSettingsGUI = new WarnSettingsGUI(services);
        this.warnDistanceGUI = new WarnDistanceGUI(services);
        this.warnSecondsGUI = new WarnSecondsGUI(services);
        this.blocksGUI = new BlocksGUI(services);
        this.editBlockGUI = new EditBlockGUI(services);
        this.resetTimeGUI = new ResetTimeGUI(services);
        this.resetPercentageGUI = new ResetPercentageGUI(services);
        this.minEfficiencyGUI = new MinEfficiencyGUI(services);
        this.minEnchantmentsGUI = new MinEnchantmentsGUI(services);
        this.addEnchantmentGUI = new AddEnchantmentGUI(services);
        this.minAttributesGUI = new MinAttributesGUI(services);
        this.addAttributeGUI = new AddAttributeGUI(services);
        this.editAttributeGUI = new EditAttributeGUI(services);
        this.resetRequirementsGUI = new ResetRequirementsGUI(services);
        this.mineRequirementsGUI = new MineRequirementsGUI(services);
        this.addResetRequirementGUI = new AddResetRequirementGUI(services);
        this.addMineRequirementGUI = new AddMineRequirementGUI(services);
        this.permissionRequirementGUI = new PermissionRequirementGUI(services);
        this.blockOptionsGUI = new BlockOptionsGUI(services);
        this.blockActionsGUI = new BlockActionsGUI(services);
        this.addBlockActionGUI = new AddBlockActionGUI(services);
        this.editItemDropActionGUI = new EditItemDropActionGUI(services);
        this.editCommandActionGUI = new EditCommandActionGUI(services);
        this.editEconomyActionGUI = new EditEconomyActionGUI(services);
        this.blockProfileGUI = new BlockProfileGUI(services);
        this.blockRegenGUI = new BlockRegenGUI(services);
        this.blockSpreadGUI = new BlockSpreadGUI(services);
        this.dropSimulatorGUI = new DropSimulatorGUI(services);
        this.extraDropsGUI = new ExtraDropsGUI(services);
        this.mineMiningOverviewGUI = new MineMiningOverviewGUI(services);
        this.mineRegenStatusGUI = new MineRegenStatusGUI(services);
        this.miningSettingsGUI = new MiningSettingsGUI(services);
        this.modifiersGUI = new ModifiersGUI(services);
        this.globalProfilesGUI = new GlobalProfilesGUI(services);
        this.defaultToolsGUI = new DefaultToolsGUI(services);
        this.toolStatsGUI = new ToolStatsGUI(services);
        this.playerStatsGUI = new PlayerStatsGUI(services);

        this.menus = new MenuRouter(services, new LegacyFrontend(this));
        this.menus.start();
    }

    public void shutdown() {
        menus.shutdown();
    }

}
