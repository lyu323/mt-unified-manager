package com.lyu323.mtunified;

import android.content.Context;
import java.io.*;
import java.util.*;
import java.util.zip.*;

/** 收录在 APK assets 里的四份完整源码快照：列表、ZIP 内文件树、读取任意源码文本、导出。 */
public final class SourceAssets {
    public static final class Pack {
        public final String name, file, repo, license, stack;
        Pack(String n,String f,String r,String l,String s){name=n;file=f;repo=r;license=l;stack=s;}
    }
    public static final Pack[] PACKS = new Pack[]{
        new Pack("MP-Manager","MP-Manager-源码.zip","AbdurazaaqMohammed/MP-Manager","GPL-3.0","Java"),
        new Pack("OpenManager","OpenManager-源码.zip","uamo11/OpenManager","GPL-3.0","Java"),
        new Pack("FreeFileManager","FreeFileManager-源码.zip","cubewhy/FreeFileManager","GPL-3.0","Kotlin / Compose"),
        new Pack("Strata","Strata-源码.zip","CluvexStudio/Strata","AGPL-3.0","Kotlin / Compose")
    };
    private static final String DIR="sources/";

    /** assets 未压缩存储，可用 openFd 拿到长度；降级用流式计数。 */
    public static long size(Context c,String f){
        try{
            android.content.res.AssetFileDescriptor d=c.getAssets().openFd(DIR+f);
            long n=d.getLength(); d.close(); return n;
        }catch(Exception e){
            try{ InputStream in=c.getAssets().open(DIR+f); long n=0; byte[] b=new byte[65536]; int k;
                while((k=in.read(b))>0) n+=k; in.close(); return n;
            }catch(Exception ex){ return 0; }
        }
    }
    /** 从 assets 里直接以 ZIP 方式读取（不解压到磁盘）。 */
    private static ZipInputStream zis(Context c,String f) throws IOException {
        return new ZipInputStream(new BufferedInputStream(c.getAssets().open(DIR+f),65536));
    }
    /** 列出 ZIP 内条目，可按关键字与扩展名过滤。 */
    public static List<String> list(Context c,String f,String filter,int max){
        List<String> out=new ArrayList<String>();
        try{
            ZipInputStream z=zis(c,f); ZipEntry e;
            String k=filter==null?"":filter.trim().toLowerCase(Locale.ROOT);
            while((e=z.getNextEntry())!=null){
                String n=e.getName();
                if(k.length()==0||n.toLowerCase(Locale.ROOT).contains(k)){
                    out.add((e.isDirectory()?"[目录] ":"")+n+"　"+e.getSize()+" B");
                    if(out.size()>=max) break;
                }
            }
            z.close();
        }catch(Exception ex){ out.add("读取失败："+ex.getMessage()); }
        return out;
    }
    public static int count(Context c,String f){
        int n=0;
        try{ ZipInputStream z=zis(c,f); while(z.getNextEntry()!=null) n++; z.close(); }
        catch(Exception ignored){}
        return n;
    }
    /** 读取 ZIP 内某个文本文件的源码（上限 60KB，避免超大文件卡界面）。 */
    public static String read(Context c,String f,String entry){
        try{
            ZipInputStream z=zis(c,f); ZipEntry e;
            while((e=z.getNextEntry())!=null){
                if(e.getName().equals(entry)){
                    ByteArrayOutputStream o=new ByteArrayOutputStream();
                    byte[] b=new byte[8192]; int k, total=0;
                    while((k=z.read(b))>0){ o.write(b,0,k); total+=k; if(total>60000) break; }
                    z.close();
                    String s=new String(o.toByteArray(),"UTF-8");
                    if(total>60000) s+="\n…（已截断至 60KB）";
                    return s;
                }
            }
            z.close();
        }catch(Exception ex){ return "读取失败："+ex.getMessage(); }
        return "未找到该条目";
    }
    /** 把整份源码 ZIP 原样导出到公共 Download 目录。 */
    public static String export(final Context c,String f,final File dir){
        try{
            if(!dir.exists()&&!dir.mkdirs()) return "无法创建目标目录";
            final File out=new File(dir,f);
            InputStream in=c.getAssets().open(DIR+f);
            OutputStream o=new FileOutputStream(out);
            byte[] b=new byte[65536]; int k; long n=0;
            while((k=in.read(b))>0){ o.write(b,0,k); n+=k; }
            o.close(); in.close();
            return "已导出 "+out.getAbsolutePath()+"（"+ZipTools.fmt(n)+"）";
        }catch(Exception e){ return "导出失败："+e.getMessage()+"（检查「所有文件访问」权限）"; }
    }
    private SourceAssets(){}
}
