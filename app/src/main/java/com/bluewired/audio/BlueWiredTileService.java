package com.bluewired.audio;

import android.content.ComponentName;
import android.content.Intent;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.widget.Toast;

public final class BlueWiredTileService extends TileService {
    private AdbClient adb;
    @Override public void onStartListening() {
        super.onStartListening(); adb = new AdbClient(this); sync();
    }
    @Override public void onClick() {
        super.onClick();
        if (isLocked()) { unlockAndRun(this::toggle); return; }
        toggle();
    }
    private void toggle() {
        String host=getSharedPreferences("adb_connection",0).getString("host","");
        String port=getSharedPreferences("adb_connection",0).getString("port","");
        if (host.isEmpty()||port.isEmpty()) {
            Toast.makeText(this,"Open BlueWired and pair wireless debugging first.",Toast.LENGTH_LONG).show();
            Intent i=new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivityAndCollapse(i);
            return;
        }
        setState(Tile.STATE_UNAVAILABLE,"Checking audio routing…");
        adb.queryRoute(host,port,(current,error)->{
            if(error!=null){setState(Tile.STATE_INACTIVE,"ADB unavailable · Open BlueWired to reconnect");return;}
            AdbClient.Callback changed=(text,e)->{
                if(e!=null){setState(Tile.STATE_INACTIVE,"Routing failed · Open BlueWired");return;}
                sync();
            };
            if("ROUTE_ON".equals(current))adb.restore(host,port,changed);else adb.enable(host,port,changed);
        });
    }
    private void sync() {
        String host=getSharedPreferences("adb_connection",0).getString("host","");
        String port=getSharedPreferences("adb_connection",0).getString("port","");
        if(host.isEmpty()||port.isEmpty()){setState(Tile.STATE_INACTIVE,"Pair BlueWired in the app first");return;}
        adb.queryRoute(host,port,(state,error)->{
            if(error!=null){setState(Tile.STATE_INACTIVE,"Not connected · Open BlueWired");return;}
            boolean on="ROUTE_ON".equals(state);
            setState(on?Tile.STATE_ACTIVE:Tile.STATE_INACTIVE,on?"Bluetooth + USB routing selected":"System audio routing");
        });
    }
    private void setState(int state,String subtitle){
        Tile t=getQsTile();if(t==null)return;t.setLabel("BlueWired");t.setSubtitle(subtitle);t.setState(state);t.updateTile();
    }
}
