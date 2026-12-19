package org.dualsound;

import android.media.AudioDeviceAttributes;
import android.media.IAudioService;
import android.os.ServiceManager;
import java.util.ArrayList;

/**
 * Reconstructed from the classes.dex shipped in app/src/main/assets/routing-helper.jar.
 *
 * This is included for source inspection. The app still executes the unchanged packaged
 * helper asset; this file is not compiled by the normal Gradle build. IAudioService is a
 * non-SDK Android interface and requires the helper to run in the ADB shell process.
 */
public final class RouteTest {
    private RouteTest() { }

    public static void main(String[] args) {
        IAudioService audioService = IAudioService.Stub.asInterface(
                ServiceManager.getService("audio"));
        int result;

        if (args[0].equals("rollback")) {
            result = audioService.removePreferredDevicesForStrategy(5);
        } else {
            ArrayList<AudioDeviceAttributes> devices = new ArrayList<>();
            devices.add(new AudioDeviceAttributes(2, 22, "card=1;device=0"));
            devices.add(new AudioDeviceAttributes(2, 8, "01:02:03:04:49:61"));
            result = audioService.setPreferredDevicesForStrategy(5, devices);
        }

        System.out.println(result);
    }
}
