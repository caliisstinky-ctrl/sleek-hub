package com.sleekhub.app;
import android.content.*;import android.database.*;import android.net.Uri;import android.os.*;
import java.io.*;
// Serves a downloaded APK from Hub's cache to Sleek Installer (explicit
// intent + URI grant only). Hub itself holds no install permission, so
// the non-root install path is this handoff: Installer shows the confirm
// UI and does the install under its own permission.
public class ShareProvider extends ContentProvider{
 public boolean onCreate(){return true;}
 public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
  String name=uri.getLastPathSegment();
  if(name==null||name.contains("/")||name.contains("..")||!name.endsWith(".apk"))
   throw new FileNotFoundException("bad name");
  File f=new File(getContext().getCacheDir(),name);
  if(!f.exists())throw new FileNotFoundException(name);
  return ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY);}
 public String getType(Uri uri){return "application/vnd.android.package-archive";}
 public Cursor query(Uri u,String[] p,String s,String[] a,String o){return null;}
 public Uri insert(Uri u,ContentValues v){return null;}
 public int delete(Uri u,String s,String[] a){return 0;}
 public int update(Uri u,ContentValues v,String s,String[] a){return 0;}
}
