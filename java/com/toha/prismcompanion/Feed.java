package com.toha.prismcompanion;
import android.content.Context;
import android.net.*;
import android.os.SystemClock;
import org.json.JSONObject;
import java.io.*;
import java.util.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.*;
final class Feed {
 private final ConnectivityManager cm;
 private Socket socket; private boolean closed;
 Feed(Context c){cm=(ConnectivityManager)c.getSystemService(Context.CONNECTIVITY_SERVICE);}
 synchronized void cancel(){closed=true;if(socket!=null)try{socket.close();}catch(IOException ignored){}}
 private synchronized void watch(Socket s)throws IOException{if(closed){s.close();throw new IOException();}socket=s;}
 Network wifi(Wire.Pair p)throws Wire.Error{
  Network n=cm.getActiveNetwork();NetworkCapabilities cap=n==null?null:cm.getNetworkCapabilities(n);LinkProperties lp=n==null?null:cm.getLinkProperties(n);
  if(cap==null||lp==null||!cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)||cap.hasTransport(NetworkCapabilities.TRANSPORT_VPN)||!cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN))throw new Wire.Error("Подключи телефон к тому же Wi-Fi, что и ПК. Активный VPN для этого подключения не подходит.");
  for(LinkAddress l:lp.getLinkAddresses())if(Wire.same(l.getAddress().getAddress(),p.addr,l.getPrefixLength()))return n;
  throw new Wire.Error("ПК не в подсети этого Wi-Fi. Проверь сеть и возьми свежий код.");
 }
 JSONObject read(Wire.Pair pair)throws Exception{
  Network network=wifi(pair);InetAddress destination=InetAddress.getByAddress(pair.addr);
  Socket base=network.getSocketFactory().createSocket();watch(base);
  try {base.connect(new InetSocketAddress(destination,pair.port),3500);base.setSoTimeout(3500);
    SSLContext ctx=SSLContext.getInstance("TLS");ctx.init(null,new TrustManager[]{new Wire.Trust(pair)},null);
    try(SSLSocket secure=(SSLSocket)ctx.getSocketFactory().createSocket(base,pair.host,pair.port,true)){
     watch(secure);ArrayList<String> prots=new ArrayList<>();for(String pr:secure.getSupportedProtocols())if(pr.equals("TLSv1.2")||pr.equals("TLSv1.3"))prots.add(pr);
     secure.setEnabledProtocols(prots.toArray(new String[0]));secure.startHandshake();if(!network.equals(wifi(pair)))throw new Wire.Error("Сеть изменилась. Подключись ещё раз.");
     String request="GET /v1/status HTTP/1.1\r\nHost: "+pair.host+":"+pair.port+"\r\nAuthorization: Bearer "+pair.token+"\r\nAccept: application/json\r\nConnection: close\r\n\r\n";
     secure.getOutputStream().write(request.getBytes(StandardCharsets.US_ASCII));secure.getOutputStream().flush();
     InputStream in=new BufferedInputStream(secure.getInputStream());int[] budget={8192};String status=line(in,budget);if(!status.matches("HTTP/1\\.[01] 200( .*)?")){if(status.matches("HTTP/1\\.[01] (401|403)( .*)?"))throw new Wire.Error("Код больше не действует. Создай новый на ПК.");if(status.matches("HTTP/1\\.[01] 3[0-9][0-9]( .*)?"))throw new Wire.Error("Перенаправление запрещено. Проверь адрес на ПК.");throw new Wire.Error("Prism на ПК не готов передавать показатели.");}
     int size=-1;boolean chunked=false,json=false;String ln;while(!(ln=line(in,budget)).isEmpty()){int i=ln.indexOf(':');if(i<1)throw new IOException();String key=ln.substring(0,i).trim().toLowerCase(Locale.ROOT),val=ln.substring(i+1).trim();if(key.equals("content-length")){if(!val.matches("[0-9]{1,6}")||size>=0)throw new IOException();size=Integer.parseInt(val);}else if(key.equals("transfer-encoding")){if(!val.equalsIgnoreCase("chunked"))throw new IOException();chunked=true;}else if(key.equals("content-type"))json=val.split(";",2)[0].trim().equalsIgnoreCase("application/json");}
     if(!json||size>32768||(chunked&&size>=0))throw new IOException();
     ByteArrayOutputStream body=new ByteArrayOutputStream();if(chunked){while(true){String l=line(in,budget).split(";",2)[0];if(!l.matches("[a-fA-F0-9]{1,6}"))throw new IOException();int len=Integer.parseInt(l,16);if(len==0)break;if(body.size()+len>32768)throw new IOException();take(in,body,len);if(!line(in,budget).isEmpty())throw new IOException();}}
     else if(size>=0)take(in,body,size);else {byte[] buf=new byte[2048];int count;while((count=in.read(buf))!=-1){if(body.size()+count>32768)throw new IOException();body.write(buf,0,count);}}
     return Wire.status(body.toString("UTF-8"));
    }
  }finally{try{base.close();}finally{synchronized(this){socket=null;}}}
 }
 static void take(InputStream in,OutputStream out,int len)throws IOException{byte[] buf=new byte[1024];while(len>0){int n=in.read(buf,0,Math.min(len,buf.length));if(n<1)throw new EOFException();out.write(buf,0,n);len-=n;}}
 static String line(InputStream in,int[] budget)throws IOException{ByteArrayOutputStream b=new ByteArrayOutputStream();int n;while(--budget[0]>=0&&(n=in.read())!=-1){if(n==10)return b.toString("US-ASCII").replaceFirst("\\r$","");b.write(n);}throw new IOException();}
}
