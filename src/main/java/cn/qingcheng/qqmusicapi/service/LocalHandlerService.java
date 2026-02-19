package cn.qingcheng.qqmusicapi.service;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import java.util.*;
@Service
public class LocalHandlerService {
  private final WebClient qqmusicWebClient; private final QqMusicClient client;
  public LocalHandlerService(WebClient qqmusicWebClient, CredentialStore credentialStore, QqMusicClient client){this.qqmusicWebClient=qqmusicWebClient; this.client=client;}
  public Object invoke(String handler, Map<String,String> query, Boolean enableSign){
    return switch(handler){
      case "album_get_cover" -> albumGetCover(query);
      case "search_quick_search" -> searchQuickSearch(query);
      case "user_get_euin" -> userGetEuin(query);
      case "singer_list_index_all" -> singerListIndexAll(query, enableSign);
      case "singer_songs_list_all" -> singerSongsListAll(query, enableSign);
      case "singer_album_list_all" -> singerAlbumListAll(query, enableSign);
      case "singer_mv_list_all" -> singerMvListAll(query, enableSign);
      case "songlist_songlist_all" -> songlistAllSongs(query, enableSign);
      default -> Map.of("error","unknown local handler","handler",handler);
    }; 
  }
  private Object albumGetCover(Map<String,String> q){ String mid=q.getOrDefault("mid",""); int size=parseInt(q.get("size"),300); if(!(size==150||size==300||size==500||size==800)) return Map.of("error","not supported size","supported",List.of(150,300,500,800)); String url="https://y.gtimg.cn/music/photo_new/T002R"+size+"x"+size+"M000"+mid+".jpg"; return Map.of("url",url);} 
  private Object searchQuickSearch(Map<String,String> q){ String key=q.getOrDefault("keyword", q.getOrDefault("key","")); if(key.isBlank()) return Map.of("error","keyword is required"); return qqmusicWebClient.get().uri(u->u.scheme("https").host("c.y.qq.com").path("/splcloud/fcgi-bin/smartbox_new.fcg").queryParam("key",key).build()).retrieve().bodyToMono(Object.class).block(); }
  private Object userGetEuin(Map<String,String> q){ String musicid=q.getOrDefault("musicid", q.getOrDefault("uin","")); if(musicid.isBlank()) return Map.of("error","musicid is required"); return qqmusicWebClient.get().uri(u->u.scheme("https").host("c6.y.qq.com").path("/rsc/fcgi-bin/fcg_get_profile_homepage.fcg").queryParam("ct",20).queryParam("cv",4747474).queryParam("cid",205360838).queryParam("userid",musicid).build()).retrieve().bodyToMono(Object.class).block(); }
  private Object singerListIndexAll(Map<String,String> q, Boolean enableSign){ int area=parseInt(q.get("area"),-100); int sex=parseInt(q.get("sex"),-100); int genre=parseInt(q.get("genre"),-100); int index=parseInt(q.get("index"),-100);
    Map<String,Object> params=new LinkedHashMap<>(); params.put("area",area); params.put("sex",sex); params.put("genre",genre); params.put("index",index); params.put("sin",0); params.put("cur_page",1);
    Object first=client.call("music.musichallSinger.SingerList","GetSingerListIndex",params, enableSign, null);
    if(!(first instanceof Map<?,?> m)) return first;
    int total=(m.get("total") instanceof Number n)? n.intValue():0; List<Object> list=(m.get("singerlist") instanceof List<?> l)? new ArrayList<>(l): new ArrayList<>(); if(total<=80) return list;
    int pages=total/80; int sin=80; for(int page=2; page<=pages+1; page++){ Map<String,Object> p=new LinkedHashMap<>(params); p.put("sin",sin); p.put("cur_page",page); Object resp=client.call("music.musichallSinger.SingerList","GetSingerListIndex",p, enableSign, null); if(resp instanceof Map<?,?> mm && mm.get("singerlist") instanceof List<?> l2) list.addAll(l2); sin+=80; }
    return list; }
  private Object singerSongsListAll(Map<String,String> q, Boolean enableSign){ String mid=q.getOrDefault("mid",""); if(mid.isBlank()) return Map.of("error","mid is required"); Map<String,Object> params=new LinkedHashMap<>(); params.put("singerMid",mid); params.put("order",1); params.put("number",30); params.put("begin",0);
    Object first=client.call("musichall.song_list_server","GetSingerSongList",params, enableSign, null); if(!(first instanceof Map<?,?> m)) return first; int total=(m.get("totalNum") instanceof Number n)? n.intValue():0; List<Object> songs=new ArrayList<>();
    if(m.get("songList") instanceof List<?> l){ for(Object o:l){ if(o instanceof Map<?,?> it){ Object info=it.get("songInfo"); if(info!=null) songs.add(info);} } }
    for(int begin=30; begin<total; begin+=30){ Map<String,Object> p=new LinkedHashMap<>(params); p.put("begin",begin); Object resp=client.call("musichall.song_list_server","GetSingerSongList",p, enableSign, null); if(resp instanceof Map<?,?> mm && mm.get("songList") instanceof List<?> l2){ for(Object o:l2){ if(o instanceof Map<?,?> it){ Object info=it.get("songInfo"); if(info!=null) songs.add(info);} } } }
    return songs; }
  private Object singerAlbumListAll(Map<String,String> q, Boolean enableSign){ String mid=q.getOrDefault("mid",""); if(mid.isBlank()) return Map.of("error","mid is required"); Map<String,Object> params=new LinkedHashMap<>(); params.put("singerMid",mid); params.put("order",1); params.put("number",30); params.put("begin",0);
    Object first=client.call("music.musichallAlbum.AlbumListServer","GetAlbumList",params, enableSign, null); if(!(first instanceof Map<?,?> m)) return first; int total=(m.get("total") instanceof Number n)? n.intValue():0; List<Object> albums=(m.get("albumList") instanceof List<?> l)? new ArrayList<>(l): new ArrayList<>();
    for(int begin=30; begin<total; begin+=30){ Map<String,Object> p=new LinkedHashMap<>(params); p.put("begin",begin); Object resp=client.call("music.musichallAlbum.AlbumListServer","GetAlbumList",p, enableSign, null); if(resp instanceof Map<?,?> mm && mm.get("albumList") instanceof List<?> l2) albums.addAll(l2); }
    return albums; }
  private Object singerMvListAll(Map<String,String> q, Boolean enableSign){ String mid=q.getOrDefault("mid",""); if(mid.isBlank()) return Map.of("error","mid is required"); Map<String,Object> params=new LinkedHashMap<>(); params.put("singermid",mid); params.put("order",1); params.put("count",100); params.put("start",0);
    Object first=client.call("MvService.MvInfoProServer","GetSingerMvList",params, enableSign, null); if(!(first instanceof Map<?,?> m)) return first; int total=(m.get("total") instanceof Number n)? n.intValue():0; List<Object> mvs=(m.get("list") instanceof List<?> l)? new ArrayList<>(l): new ArrayList<>();
    for(int start=100; start<total; start+=100){ Map<String,Object> p=new LinkedHashMap<>(params); p.put("start",start); Object resp=client.call("MvService.MvInfoProServer","GetSingerMvList",p, enableSign, null); if(resp instanceof Map<?,?> mm && mm.get("list") instanceof List<?> l2) mvs.addAll(l2); }
    return mvs; }
  private Object songlistAllSongs(Map<String,String> q, Boolean enableSign){ int disstid=parseInt(q.get("songlist_id"), parseInt(q.get("disstid"), parseInt(q.get("id"),0))); int dirid=parseInt(q.get("dirid"),0); if(disstid<=0) return Map.of("error","songlist_id is required");
    List<Object> songs=new ArrayList<>(); int page=1; int total=Integer.MAX_VALUE; while((page-1)*100<total){ Map<String,Object> params=new LinkedHashMap<>(); params.put("disstid",disstid); params.put("dirid",dirid); params.put("tag",true); params.put("song_begin",100*(page-1)); params.put("song_num",100); params.put("userinfo",true); params.put("orderlist",true); params.put("onlysonglist",true);
      Object resp=client.call("music.srfDissInfo.DissInfo","CgiGetDiss",params, enableSign, null); if(resp instanceof Map<?,?> m){ if(m.get("total_song_num") instanceof Number n) total=n.intValue(); if(m.get("songlist") instanceof List<?> l) songs.addAll(l);} else return resp; page++; if(page>200) break; }
    return songs; }
  private static int parseInt(String s,int def){ try{ if(s==null||s.isBlank()) return def; return Integer.parseInt(s.trim()); }catch(Exception e){ return def; } }
}
