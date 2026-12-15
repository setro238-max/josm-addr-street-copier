// License: MIT. For details, see LICENSE file.
package org.openstreetmap.josm.plugin.neareststreet;

import org.openstreetmap.josm.gui.MainApplication;
import org.openstreetmap.josm.plugins.Plugin;
import org.openstreetmap.josm.plugins.PluginInformation;

/**
 * NearestStreet plugin entry point. Registers the
 * {@link NearestStreetAction} in the Tools menu and on the main toolbar.
 */
public class NearestStreetPlugin extends Plugin {

    public NearestStreetPlugin(PluginInformation info) {
        super(info);
        NearestStreetAction action = new NearestStreetAction();
        MainApplication.getMenu().toolsMenu.add(action);
        MainApplication.getToolbar().addCustomButton(NearestStreetAction.TOOLBAR_ID, -1, false);
    }
}
