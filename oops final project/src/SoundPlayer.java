import javax.sound.sampled.*;
import java.net.URL;

public class SoundPlayer {

    /**
     * Plays a sound from resources with a normalized volume (0.0 = silent, 1.0 = max).
     */
    public static void playSound(String path, float volume) {
        // Clamp volume between 0 and 1
        volume = Math.max(0f, Math.min(1f, volume));

        float finalVolume = volume;
        new Thread(() -> {
            try {
                URL soundURL = SoundPlayer.class.getResource(path);
                if (soundURL == null) {
                    System.err.println("Sound not found: " + path);
                    return;
                }

                AudioInputStream ais = AudioSystem.getAudioInputStream(soundURL);
                Clip clip = AudioSystem.getClip();
                clip.open(ais);

                // Adjust volume if supported
                if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                    FloatControl gainControl = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);

                    float dB;
                    if (finalVolume == 0f) {
                        dB = gainControl.getMinimum();
                    } else {
                        dB = 20f * (float) Math.log10(finalVolume);
                        dB = Math.max(gainControl.getMinimum(), Math.min(gainControl.getMaximum(), dB));
                    }
                    gainControl.setValue(dB);
                }

                clip.start();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    /** Convenience method with default volume 0.5 */
    public static void playSound(String path) {
        playSound(path, 0.5f);
    }

    /** Test main method */
    public static void main(String[] args) {
        System.out.println("Playing test sound...");

        // Replace with your actual resource file
        String soundPath = "/sound/menu_start.wav";

        // Play sound at 50% volume
        playSound(soundPath, 0.5f);

        // Keep program alive so sound can play
        try {
            Thread.sleep(5000); // adjust based on sound length
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        System.out.println("Sound finished.");
    }
}
