package org.openstreetmap.josm.plugins.addrstreetcopier;

import static org.openstreetmap.josm.tools.I18n.tr;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.Set;

import org.openstreetmap.josm.actions.JosmAction;
import org.openstreetmap.josm.data.osm.DataSelectionListener;
import org.openstreetmap.josm.data.osm.DataSet;
import org.openstreetmap.josm.data.osm.OsmPrimitive;
import org.openstreetmap.josm.data.osm.Way;
import org.openstreetmap.josm.data.osm.event.SelectionEventManager;
import org.openstreetmap.josm.gui.MainApplication;
import org.openstreetmap.josm.gui.MainMenu;
import org.openstreetmap.josm.gui.Notification;
import org.openstreetmap.josm.plugins.Plugin;
import org.openstreetmap.josm.plugins.PluginInformation;
import org.openstreetmap.josm.tools.Shortcut;

public class AddrStreetCopierPlugin extends Plugin implements DataSelectionListener {

    private static volatile String bufferedStreetName;

    private final CopyStreetAction copyStreetAction;

    public AddrStreetCopierPlugin(PluginInformation info) {
        super(info);
        SelectionEventManager.getInstance().addSelectionListener(this);
        copyStreetAction = new CopyStreetAction();
        MainMenu.add(MainApplication.getMenu().moreToolsMenu, copyStreetAction);
    }

    @Override
    public void selectionChanged(SelectionChangeEvent event) {
        Set<OsmPrimitive> selection = event.getSelection();
        if (selection.size() != 1) {
            return;
        }
        OsmPrimitive selected = selection.iterator().next();
        if (selected instanceof Way && selected.hasKey("highway") && selected.hasKey("name")) {
            bufferedStreetName = selected.get("name");
        }
    }

    public static String getBufferedStreetName() {
        return bufferedStreetName;
    }

    private class CopyStreetAction extends JosmAction {

        CopyStreetAction() {
            super(tr("Paste street name into addr:street"),
                    (String) null,
                    tr("Copies the name of the last selected highway into addr:street of the selected building(s)"),
                    Shortcut.registerShortcut("addrstreetcopier:paste_t",
                            tr("Paste street name into addr:street"),
                            KeyEvent.VK_T, Shortcut.SHIFT),
                    false,
                    null,
                    false);
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            DataSet dataSet = getLayerManager().getEditDataSet();
            if (dataSet == null) {
                return;
            }
            if (bufferedStreetName == null) {
                new Notification(tr("No street name stored yet. Select a named highway first.")).show();
                return;
            }
            int updated = 0;
            for (OsmPrimitive primitive : dataSet.getSelected()) {
                if (primitive.hasKey("building")) {
                    primitive.put("addr:street", bufferedStreetName);
                    updated++;
                }
            }
            if (updated > 0) {
                new Notification(tr("{0} object(s) got addr:street={1}", updated, bufferedStreetName)).show();
            } else {
                new Notification(tr("No object with key ''building'' in the selection.")).show();
            }
        }
    }
}
