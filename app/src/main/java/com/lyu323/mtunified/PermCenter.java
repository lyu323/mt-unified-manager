package com.lyu323.mtunified;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import java.io.*;
import java.util.*;

/** 统一权限中心：每一项权限都写清「对应本 APK 的哪个能力」与当前状态。 */
public final class PermCenter {
    public static final class P {
        public final String key,name,desc,needed; public final boolean granted; public final int action;
        P(String k,String n,String d,String x,boolean g,int a){key=k;name=n;desc=d;needed=x;granted=g;action=a;}
    }
    public static final int A_NONE=0,A_ALLFILES=1,A_NOTIFY=2,A_INSTALL=3,A_BATTERY=4,A_SHIZUKU=5,A_NOTIF_SETTINGS=6;

    public static List<P> check(Context c){
        List<P> l=new ArrayList<P>();
        boolean allFiles=false;
        try{
            if(Build.VERSION.SDK_INT>=30) allFiles=Environment.isExternalStorageManager();
            else allFiles=c.checkSelfPermission("android.permission.READ_EXTERNAL_STORAGE")==PackageManager.PERMISSION_GRANTED;
        }catch(Throwable ignored){}
        l.add(new P("allfiles","所有文件访问 / 存储",Build.VERSION.SDK_INT>=30?"MANAGE_EXTERNAL_STORAGE":"READ/WRITE_EXTERNAL_STORAGE",
            "双栏浏览、复制移动删除、ZIP 解压、APK 提取、文本与 Hex 编辑",allFiles,A_ALLFILES));
        boolean notify=true;
        try{ if(Build.VERSION.SDK_INT>=33) notify=c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")==PackageManager.PERMISSION_GRANTED; }
        catch(Throwable ignored){}
        l.add(new P("notify","通知","POST_NOTIFICATIONS",
            "长时间复制/解压/下载时的进度提示",notify,A_NOTIFY));
        boolean install=true;
        try{ if(Build.VERSION.SDK_INT>=26) install=c.getPackageManager().canRequestPackageInstalls(); }
        catch(Throwable ignored){}
        l.add(new P("install","安装未知应用","REQUEST_INSTALL_PACKAGES",
            "从文件页点 APK 直接安装（本 APK 只做查看与提取，不主动装包）",install,A_INSTALL));
        l.add(new P("battery","电池优化白名单","REQUEST_IGNORE_BATTERY_OPTIMIZATIONS",
            "大文件操作与长时间解压时不被系统冻结",isIgnoringBattery(c),A_BATTERY));
        l.add(new P("shizuku","Shizuku / Root 增强","SHIZUKU 或 su",
            "访问 Android/data、Android/obb、/data/data 等受限目录（可选增强）",shizukuOrRoot(),A_SHIZUKU));
        return l;
    }
    private static boolean isIgnoringBattery(Context c){
        if(Build.VERSION.SDK_INT<23) return true;
        try{
            android.os.PowerManager pm=(android.os.PowerManager)c.getSystemService(Context.POWER_SERVICE);
            return pm.isIgnoringBatteryOptimizations(c.getPackageName());
        }catch(Exception e){ return false; }
    }
    public static boolean shizukuOrRoot(){
        // 只做状态探测，不尝试提权
        try{
            String[] paths={"/system/bin/su","/system/xbin/su","/sbin/su","/su/bin/su"};
            for(String p:paths) if(new File(p).exists()) return true;
        }catch(Exception ignored){}
        try{
            Class.forName("rikka.shizuku.Shizuku"); return true;
        }catch(Throwable ignored){}
        return false;
    }
    public static Intent intent(Context c,int action){
        try{
            switch(action){
                case A_ALLFILES:
                    if(Build.VERSION.SDK_INT>=30) return new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:"+c.getPackageName()));
                    return new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+c.getPackageName()));
                case A_NOTIFY: return new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE,c.getPackageName());
                case A_INSTALL: return new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:"+c.getPackageName()));
                case A_BATTERY: return new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:"+c.getPackageName()));
                default: return new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:"+c.getPackageName()));
            }
        }catch(Exception e){ return null; }
    }
    public static String summary(Context c){
        List<P> l=check(c); int ok=0; for(P p:l) if(p.granted) ok++;
        return "已就绪 "+ok+" / "+l.size()+" 项权限";
    }
    private PermCenter(){}
}
