package com.example.colorstudio;

/** 颜色空间转换工具（RGB / HSV / HSL / HEX） */
public final class ColorUtils {
    private ColorUtils() {}

    public static class RGB { public int r, g, b; RGB(int r,int g,int b){this.r=r;this.g=g;this.b=b;} }
    public static class HSV { public float h,s,v; HSV(float h,float s,float v){this.h=h;this.s=s;this.v=v;} }
    public static class HSL { public float h,s,l; HSL(float h,float s,float l){this.h=h;this.s=s;this.l=l;} }

    public static int clamp255(float v) { return Math.max(0, Math.min(255, Math.round(v))); }
    public static float clamp01(float v) { return Math.max(0f, Math.min(1f, v)); }

    public static RGB hexToRgb(String hex) {
        if (hex == null) return null;
        hex = hex.trim().replace("#", "");
        if (hex.length() == 3) {
            char[] c = hex.toCharArray();
            hex = "" + c[0] + c[0] + c[1] + c[1] + c[2] + c[2];
        }
        if (hex.length() != 6) return null;
        try {
            return new RGB(Integer.parseInt(hex.substring(0,2),16),
                    Integer.parseInt(hex.substring(2,4),16),
                    Integer.parseInt(hex.substring(4,6),16));
        } catch (Exception e) { return null; }
    }

    public static String rgbToHex(int r,int g,int b) {
        return String.format("#%02X%02X%02X", clamp255(r), clamp255(g), clamp255(b));
    }
    public static String colorToHex(int color) {
        return rgbToHex((color>>16)&255, (color>>8)&255, color&255);
    }

    public static HSV rgbToHsv(int r,int g,int b) {
        float rf=r/255f, gf=g/255f, bf=b/255f;
        float max=Math.max(rf,Math.max(gf,bf)), min=Math.min(rf,Math.min(gf,bf)), d=max-min;
        float h=0;
        if (d!=0) {
            if (max==rf) h=60*(((gf-bf)/d)%6);
            else if (max==gf) h=60*((bf-rf)/d+2);
            else h=60*((rf-gf)/d+4);
        }
        if (h<0) h+=360;
        return new HSV(h, max==0?0:d/max, max);
    }

    public static RGB hsvToRgb(float h,float s,float v) {
        h=((h%360)+360)%360; s=clamp01(s); v=clamp01(v);
        float c=v*s, x=c*(1-Math.abs((h/60f)%2-1)), m=v-c;
        float r=0,g=0,b=0;
        if (h<60){r=c;g=x;} else if (h<120){r=x;g=c;} else if (h<180){g=c;b=x;}
        else if (h<240){g=x;b=c;} else if (h<300){r=x;b=c;} else {r=c;b=x;}
        return new RGB(clamp255((r+m)*255), clamp255((g+m)*255), clamp255((b+m)*255));
    }

    public static HSL rgbToHsl(int r,int g,int b) {
        float rf=r/255f, gf=g/255f, bf=b/255f;
        float max=Math.max(rf,Math.max(gf,bf)), min=Math.min(rf,Math.min(gf,bf)), d=max-min;
        float l=(max+min)/2f, h=0, s=0;
        if (d!=0) {
            s=d/(1-Math.abs(2*l-1));
            if (max==rf) h=60*(((gf-bf)/d)%6);
            else if (max==gf) h=60*((bf-rf)/d+2);
            else h=60*((rf-gf)/d+4);
        }
        if (h<0) h+=360;
        return new HSL(h, s*100, l*100);
    }

    public static RGB hslToRgb(float h,float s,float l) {
        h=((h%360)+360)%360; s=clamp01(s/100f); l=clamp01(l/100f);
        float c=(1-Math.abs(2*l-1))*s;
        float x=c*(1-Math.abs((h/60f)%2-1));
        float m=l-c/2f;
        float r=0,g=0,b=0;
        if (h<60){r=c;g=x;} else if (h<120){r=x;g=c;} else if (h<180){g=c;b=x;}
        else if (h<240){g=x;b=c;} else if (h<300){r=x;b=c;} else {r=c;b=x;}
        return new RGB(clamp255((r+m)*255), clamp255((g+m)*255), clamp255((b+m)*255));
    }

    public static int rgbToInt(int r,int g,int b) {
        return 0xFF000000 | (clamp255(r)<<16) | (clamp255(g)<<8) | clamp255(b);
    }
}
