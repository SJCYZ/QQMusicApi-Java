package cn.qingcheng.qqmusicapi.util;
public class Hash33Util {
  public static int hash33(String s){return hash33(s,0);} 
  public static int hash33(String s,int seed){ if(s==null) return 0; long h=seed; for(int i=0;i<s.length();i++){h=(h<<5)+h+s.charAt(i);} return (int)(h & 2147483647L);} 
}
