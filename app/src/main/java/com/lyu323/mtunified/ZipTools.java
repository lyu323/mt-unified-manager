package com.lyu323.mtunified;

import java.io.*;
import java.util.*;
import java.util.zip.*;

/** 归档能力（Strata / FreeFileManager 思路）：ZIP 只读浏览、解压、创建。 */
public final class ZipTools {
    public static String list(File f,int max){
        StringBuilder b=new StringBuilder();
        try{
            ZipFile z=new ZipFile(f); int n=0;
            Enumeration<? extends ZipEntry> e=z.entries();
            while(e.hasMoreElements()){
                ZipEntry x=e.nextElement(); n++;
                if(n<=max) b.append(x.isDirectory()?"[目录] ":"[文件] ").append(x.getName())
                    .append("　").append(x.getSize()).append(" B\n");
            }
            z.close();
            if(n>max) b.append("… 共 ").append(n).append(" 项，仅显示前 ").append(max).append(" 项");
        }catch(Exception ex){ return "无法读取 ZIP："+ex.getMessage(); }
        return b.length()==0?"空归档":b.toString();
    }
    public static String extract(File f,File dir){
        if(!dir.exists()&&!dir.mkdirs()) return "无法创建目标目录";
        int n=0; long bytes=0;
        try{
            ZipFile z=new ZipFile(f);
            Enumeration<? extends ZipEntry> e=z.entries();
            while(e.hasMoreElements()){
                ZipEntry x=e.nextElement();
                File t=new File(dir,x.getName());
                if(!t.getCanonicalPath().startsWith(dir.getCanonicalPath()+File.separator)
                        && !t.getCanonicalPath().equals(dir.getCanonicalPath())) continue; // 防 Zip Slip
                if(x.isDirectory()){ t.mkdirs(); continue; }
                File p=t.getParentFile(); if(p!=null&&!p.exists()) p.mkdirs();
                InputStream in=z.getInputStream(x); OutputStream o=new FileOutputStream(t);
                byte[] buf=new byte[16384]; int k;
                while((k=in.read(buf))>0){ o.write(buf,0,k); bytes+=k; }
                o.close(); in.close(); n++;
            }
            z.close();
        }catch(Exception ex){ return "解压失败："+ex.getMessage(); }
        return "已解压 "+n+" 个文件，"+fmt(bytes)+" → "+dir.getAbsolutePath();
    }
    /** 把一个目录（或单个文件）打成 ZIP。 */
    public static String create(List<File> src,File out){
        try{
            ZipOutputStream z=new ZipOutputStream(new FileOutputStream(out));
            for(File f:src) add(z,f,f.getParent()==null?"":f.getParent());
            z.close();
            return "已创建 "+out.getName()+"（"+fmt(out.length())+"）";
        }catch(Exception ex){ return "创建失败："+ex.getMessage(); }
    }
    private static void add(ZipOutputStream z,File f,String base) throws IOException {
        String rel=f.getAbsolutePath();
        if(base.length()>0&&rel.startsWith(base)) rel=rel.substring(base.length());
        while(rel.startsWith("/")||rel.startsWith(File.separator)) rel=rel.substring(1);
        if(rel.length()==0) rel=f.getName();
        if(f.isDirectory()){
            z.putNextEntry(new ZipEntry(rel+"/")); z.closeEntry();
            File[] c=f.listFiles(); if(c!=null) for(File x:c) add(z,x,base);
        }else{
            z.putNextEntry(new ZipEntry(rel));
            InputStream in=new FileInputStream(f); byte[] b=new byte[16384]; int n;
            while((n=in.read(b))>0) z.write(b,0,n);
            in.close(); z.closeEntry();
        }
    }
    public static String fmt(long n){
        if(n<1024) return n+" B";
        if(n<1048576) return String.format(Locale.CHINA,"%.1f KB",n/1024.0);
        return String.format(Locale.CHINA,"%.1f MB",n/1048576.0);
    }
    private ZipTools(){}
}
