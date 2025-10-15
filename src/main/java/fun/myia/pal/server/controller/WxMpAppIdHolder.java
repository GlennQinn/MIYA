package fun.myia.pal.server.controller;


/**
 * @Author:
 * @Date:
 */
public class WxMpAppIdHolder {

    private final static InheritableThreadLocal<String> WX_MP_CONFIG_STORAGE_CHOSE = new InheritableThreadLocal<String>() {
        @Override
        protected String initialValue() {
            return "default";
        }
    };

    public static String get() {
        return WX_MP_CONFIG_STORAGE_CHOSE.get();
    }

    public static void set(String label) {
        WX_MP_CONFIG_STORAGE_CHOSE.set(label);
    }

}
