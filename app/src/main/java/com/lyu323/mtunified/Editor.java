package com.lyu323.mtunified;

import java.io.*;
import java.util.*;

/** 文本编辑器与十六进制查看（FreeFileManager / Strata / OpenManager 共同能力）。 */
public final class Editor {
    public static String readText(File f,int max){
        try{
            if(f.length()>2*1024*1024) return "文件超过 2MB，仅提供前 "+max+" 字符预览（本 APK 不加载超大文本进内存）。";
            byte[] d=read(f);
            String s=new String(d,"UTF-8");
            // 简单二进制判定
            int zero=0; for(int i=0;i<Math.min(d.length,4096);i++) if(d[i]==0) zero++;
            if(zero>8) return "［疑似二进制文件］请用十六进制查看\n\n"+hex(d,0,Math.min(d.length,4096));
            return s.length()>max?s.substring(0,max)+"\n…（已截断）":s;
        }catch(Exception e){ return "读取失败："+e.getMessage(); }
    }
    public static String saveText(File f,String s){
        try{ write(f,s.getBytes("UTF-8")); return "已保存："+f.getName(); }
        catch(Exception e){ return "保存失败："+e.getMessage(); }
    }
    public static String hex(File f,long off,int len){
        try{
            byte[] d=read(f);
            int s=(int)Math.min(off,d.length);
            return "偏移 "+s+" / "+d.length+" 字节\n\n"+hex(d,s,Math.min(len,d.length-s));
        }catch(Exception e){ return "读取失败："+e.getMessage(); }
    }
    private static String hex(byte[] d,int off,int len){
        StringBuilder b=new StringBuilder();
        for(int i=off;i<off+len;i+=16){
            b.append(String.format(Locale.CHINA,"%08X  ",i));
            for(int j=0;j<16;j++){
                if(i+j<off+len) b.append(String.format("%02X ",d[i+j]&0xff)); else b.append("   ");
                if(j==7) b.append(' ');
            }
            b.append(" |");
            for(int j=0;j<16&&i+j<off+len;j++){
                int c=d[i+j]&0xff; b.append(c>=32&&c<127?(char)c:'.');
            }
            b.append("|\n");
        }
        return b.toString();
    }
    public static byte[] read(File f) throws IOException {
        long n=f.length(); if(n>8*1024*1024) n=8*1024*1024;
        byte[] d=new byte[(int)n]; InputStream in=new FileInputStream(f);
        int g=0; while(g<d.length){ int k=in.read(d,g,d.length-g); if(k<0) break; g+=k; }
        in.close(); return g==d.length?d:Arrays.copyOf(d,g);
    }
    public static void write(File f,byte[] d) throws IOException {
        OutputStream o=new FileOutputStream(f); o.write(d); o.close();
    }
    private Editor(){}
}
