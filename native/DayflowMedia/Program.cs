using Windows.Media.Control;
using NAudio.Wave;
using System.Text;
using System.Buffers.Binary;
using System.Globalization;

// Windows-only optional adapter. No microphone, network or file writes.
static class Program {
    static readonly object Gate = new();
    static string B64(string? s) { s ??= ""; return Convert.ToBase64String(Encoding.UTF8.GetBytes(s.Length>512?s[..512]:s)); }
    static void Send(string s) { lock(Gate) { Console.WriteLine(s); Console.Out.Flush(); } }
    static volatile string chosen="";static string artKey="",listKey="";
    // Uses the session chosen by the user, else the current one, else any session that is playing.
    static GlobalSystemMediaTransportControlsSession? Pick(GlobalSystemMediaTransportControlsSessionManager? m) {
        if(m==null)return null; var all=m.GetSessions();
        if(chosen!="")foreach(var s in all)if(s.SourceAppUserModelId==chosen)return s;
        var current=m.GetCurrentSession(); if(current?.GetPlaybackInfo().PlaybackStatus==GlobalSystemMediaTransportControlsSessionPlaybackStatus.Playing)return current;
        foreach(var s in all)if(s.GetPlaybackInfo().PlaybackStatus==GlobalSystemMediaTransportControlsSessionPlaybackStatus.Playing)return s;
        return current;
    }
    static void Sessions(GlobalSystemMediaTransportControlsSessionManager? m) { if(m==null)return; var line="S\t"+string.Join('\t',m.GetSessions().Take(10).Select(x=>B64(x.SourceAppUserModelId))); if(line!=listKey){listKey=line;Send(line);} }
    static async Task Art(GlobalSystemMediaTransportControlsSessionMediaProperties info,string app) {
        var key=app+"|"+info.Title+"|"+info.Artist+"|"+(info.Thumbnail!=null); if(key==artKey)return; artKey=key;
        if(info.Thumbnail==null){Send("P\t");return;}
        using var stream=await info.Thumbnail.OpenReadAsync(); if(stream.Size==0||stream.Size>480000){Send("P\t");return;}
        var bytes=new byte[stream.Size]; using var net=stream.AsStreamForRead(); await net.ReadExactlyAsync(bytes); Send("P\t"+Convert.ToBase64String(bytes));
    }
    static async Task Locate() {
        var access=await Windows.Devices.Geolocation.Geolocator.RequestAccessAsync();
        if(access!=Windows.Devices.Geolocation.GeolocationAccessStatus.Allowed){Send("DENIED");return;}
        var p=await new Windows.Devices.Geolocation.Geolocator{DesiredAccuracyInMeters=5000}.GetGeopositionAsync();
        var c=p.Coordinate.Point.Position; Send(string.Create(CultureInfo.InvariantCulture,$"OK\t{c.Latitude:F1}\t{c.Longitude:F1}"));
    }
    static async Task Main(string[] args) {
        if(args.Contains("--locate")) { try{await Locate();}catch(Exception e){Send("ERROR\t"+e.GetType().Name);} return; }
        using var cancellation = new CancellationTokenSource();
        var token=cancellation.Token;
        GlobalSystemMediaTransportControlsSessionManager? manager=null;
        try { manager=await GlobalSystemMediaTransportControlsSessionManager.RequestAsync(); }
        catch(Exception e) { Send("E\t"+B64("Windows media unavailable: "+e.GetType().Name)); }
        WasapiLoopbackCapture? capture=null;
        if(args.Contains("--audio")) {
            try {
                capture=new WasapiLoopbackCapture();
                var format=capture.WaveFormat;
                var block=new byte[4096]; int cursor=0; long last=0;
                bool isFloat=format.Encoding==WaveFormatEncoding.IeeeFloat || (format is WaveFormatExtensible ext && ext.SubFormat==new Guid("00000003-0000-0010-8000-00aa00389b71"));
                if((isFloat && format.BitsPerSample!=32)||(!isFloat && format.BitsPerSample!=16 && format.BitsPerSample!=24 && format.BitsPerSample!=32)) throw new NotSupportedException("Audio format");
                capture.DataAvailable += (_, e) => {
                    int bytes=format.BitsPerSample/8;
                    for(int offset=0;offset+format.BlockAlign<=e.BytesRecorded;offset+=format.BlockAlign) {
                        double mono=0;
                        for(int ch=0;ch<format.Channels;ch++) { int at=offset+ch*bytes; double v;
                            if(isFloat) v=BitConverter.ToSingle(e.Buffer,at);
                            else if(bytes==2) v=BinaryPrimitives.ReadInt16LittleEndian(e.Buffer.AsSpan(at,2))/32768.0;
                            else if(bytes==3) {int p=e.Buffer[at]|(e.Buffer[at+1]<<8)|(e.Buffer[at+2]<<16); if((p&0x800000)!=0)p|=unchecked((int)0xff000000);v=p/8388608.0;}
                            else v=BinaryPrimitives.ReadInt32LittleEndian(e.Buffer.AsSpan(at,4))/2147483648.0;
                            mono+=double.IsFinite(v)?v:0;
                        }
                        BinaryPrimitives.WriteInt16LittleEndian(block.AsSpan(cursor,2),(short)Math.Round(Math.Clamp(mono/format.Channels,-1,1)*32767));cursor+=2;
                        if(cursor==block.Length){long now=Environment.TickCount64;if(now-last>=80){Send("A\t"+format.SampleRate+"\t"+Convert.ToBase64String(block));last=now;}cursor=0;}
                    }
                };
                capture.RecordingStopped += (_,e)=> { if(e.Exception!=null) Send("E\t"+B64("Playback capture stopped")); };
                capture.StartRecording();
            } catch(Exception e) { capture?.Dispose(); capture=null;Send("E\t"+B64("Audio capture unavailable: "+e.GetType().Name)); }
        }
        var commandLoop=Task.Run(async()=>{try{while(true){var command=await Console.In.ReadLineAsync();if(command==null)break;var session=Pick(manager);if(session==null)continue;try{switch(command){case "toggle":await session.TryTogglePlayPauseAsync();break;case "next":await session.TrySkipNextAsync();break;case "session": {var ids=manager!.GetSessions().Select(x=>x.SourceAppUserModelId).Distinct().ToList();if(ids.Count>0)chosen=ids[(ids.IndexOf(session.SourceAppUserModelId)+1)%ids.Count];break;} case "previous":await session.TrySkipPreviousAsync();break;}}catch(Exception e){Send("E\t"+B64("Transport unavailable: "+e.GetType().Name));}}}finally{cancellation.Cancel();}});
        try { while(!token.IsCancellationRequested) {
            try {Sessions(manager);var session=Pick(manager);if(session==null){artKey="";Send("M\t\t\t\t\tfalse\t0\t0");}else {var info=await session.TryGetMediaPropertiesAsync();await Art(info,session.SourceAppUserModelId);var playback=session.GetPlaybackInfo();var time=session.GetTimelineProperties();bool playing=playback.PlaybackStatus==GlobalSystemMediaTransportControlsSessionPlaybackStatus.Playing;double pos=time.Position.TotalMilliseconds; if(playing)pos+=Math.Clamp((DateTimeOffset.UtcNow-time.LastUpdatedTime).TotalMilliseconds,0,600000)*(playback.PlaybackRate??1);long duration=(long)Math.Max(0,time.EndTime.TotalMilliseconds);long position=(long)Math.Clamp(pos,0,duration>0?duration:long.MaxValue);Send(string.Join('\t',"M",B64(info.Title),B64(info.Artist),B64(info.AlbumTitle),B64(session.SourceAppUserModelId),playing?"true":"false",position.ToString(CultureInfo.InvariantCulture),duration.ToString(CultureInfo.InvariantCulture)));}}
            catch(Exception e){Send("E\t"+B64("Media session unavailable: "+e.GetType().Name));}
            await Task.Delay(1000,token);
        }} catch(OperationCanceledException){} finally{if(capture!=null){capture.StopRecording();capture.Dispose();}}
        await commandLoop;
    }
}
