package com.hypersound.xposed;

/** All overridable system sound events. */
public enum SoundEvent {
    SCREEN_ON("Screen On", "Sound when the screen turns on"),
    SCREEN_OFF("Screen Off", "Sound when the screen turns off"),
    LOCK("Lock", "Sound when the device locks"),
    UNLOCK("Unlock", "Sound when the device unlocks"),
    FINGERPRINT_SUCCESS("Fingerprint Success", "Sound on successful fingerprint authentication"),
    FINGERPRINT_FAIL("Fingerprint Fail", "Sound on failed fingerprint authentication"),
    BOOT("Boot", "Sound during boot sequence"),
    LOW_BATTERY("Low Battery", "Low battery warning sound"),
    VOLUME_CHANGE("Volume Change", "Volume adjustment feedback"),
    SCREENSHOT("Screenshot", "Screen capture click"),
    CHARGING("Charging", "Charging connection tone"),
    NOTIFICATION("Notification", "Incoming notification sound"),
    LOW_STORAGE("Low Storage", "Low storage warning"),
    CAMERA_SHUTTER("Camera Shutter", "Camera shutter click"),
    NFC("NFC", "NFC detection tone"),
    TOUCH("Touch Feedback", "Touch feedback click"),
    KEYBOARD("Keyboard", "Keyboard typing sound"),
    ERROR("System Error", "System error alert");

    public final String title;
    public final String desc;

    SoundEvent(String title, String desc) {
        this.title = title;
        this.desc = desc;
    }
}
