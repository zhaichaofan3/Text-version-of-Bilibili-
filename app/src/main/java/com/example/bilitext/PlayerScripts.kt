package com.example.bilitext

/** 将 B 站 view 接口的尺寸换算为显示宽高比；rotate 为 90/270 时交换宽高。 */
internal fun videoAspectRatio(width: Int, height: Int, rotate: Int = 0): Float? {
    if (width <= 0 || height <= 0) return null
    val displayWidth = if (rotate % 180 == 0) width else height
    val displayHeight = if (rotate % 180 == 0) height else width
    if (displayWidth <= 0 || displayHeight <= 0) return null
    return displayWidth.toFloat() / displayHeight.toFloat()
}

/** 竖向视频使用窄而高的播放区域，宽高比接近 1 时仍按横屏处理。 */
internal fun isPortraitAspect(aspect: Float?): Boolean = aspect != null && aspect < 0.95f

internal object PlayerScripts {
    fun settings(rate: Float, danmaku: Boolean, subtitles: Boolean, opacity: Float, positionMs: Long, autoplay: Boolean): String = """
        (function(){
            window.__biliTextPrefs={rate:${rate.coerceIn(0.5f, 2f)},dm:$danmaku,sub:$subtitles,opacity:${opacity.coerceIn(0.2f, 1f)},position:${positionMs.coerceAtLeast(0L)},autoplay:$autoplay};
            if(!window.__biliTextApplyPrefs){
                window.__biliTextApplyPrefs=function(){
                    var p=window.__biliTextPrefs,v=document.querySelector('video');
                    if(v){
                        v.__biliTextBaseRate=p.rate;
                        if(!v.__biliTextLongPress) v.playbackRate=p.rate;
                        if(!v.__biliTextSeekApplied&&v.readyState>=1){
                            if(p.position>0) v.currentTime=Math.min(p.position/1000,Number.isFinite(v.duration)?v.duration:Infinity);
                            v.__biliTextSeekApplied=true;
                        }
                        if(v.textTracks) Array.prototype.forEach.call(v.textTracks,function(t){t.mode=p.sub?'showing':'disabled';});
                        if(!v.__biliTextPrefsBound){
                            v.__biliTextPrefsBound=true;
                            v.addEventListener('loadedmetadata',window.__biliTextApplyPrefs);
                        }
                    }
                    document.querySelectorAll('.bpx-player-dm-wrap,.bilibili-player-video-danmaku,[class*="dm-layer"],[class*="dm-item"],[class*="danmaku-item"]').forEach(function(el){el.style.display=p.dm?'':'none';el.style.opacity=p.opacity;});
                    document.querySelectorAll('[class*="subtitle"],[class*="caption"]').forEach(function(el){el.style.opacity=p.sub?'1':'0';});
                };
                var pending=false;
                new MutationObserver(function(){
                    if(pending)return;pending=true;
                    setTimeout(function(){pending=false;window.__biliTextApplyPrefs();},120);
                }).observe(document.documentElement,{childList:true,subtree:true});
            }
            window.__biliTextApplyPrefs();
        })();
    """.trimIndent()

    val gestures = """
        (function(){
            if(window.__biliTextGestureHook)return;
            window.__biliTextGestureHook=true;
            var start=null,longTimer=null,lastTap=0,longPressed=false;
            function cancelLong(){
                clearTimeout(longTimer);longTimer=null;
                var v=document.querySelector('video');
                if(v&&v.__biliTextLongPress){v.__biliTextLongPress=false;v.playbackRate=v.__biliTextBaseRate||1;}
            }
            function onCanvas(event,touch){
                var v=document.querySelector('video');
                if(!v||!touch||event.target.closest('button,a,input,[role="button"],[class*="btn"],[class*="button"],[class*="control-bar"],[class*="progress"],[class*="setting"]'))return false;
                var r=v.getBoundingClientRect();
                return touch.clientX>=r.left&&touch.clientX<=r.right&&touch.clientY>=r.top&&touch.clientY<r.bottom-45;
            }
            document.addEventListener('touchstart',function(e){
                cancelLong();start=null;longPressed=false;
                if(e.touches.length!==1||!onCanvas(e,e.touches[0]))return;
                var t=e.touches[0];start={x:t.clientX,y:t.clientY,time:Date.now()};
                longTimer=setTimeout(function(){
                    var v=document.querySelector('video');
                    if(v&&!v.paused&&start){longPressed=true;v.__biliTextLongPress=true;v.playbackRate=2;}
                },600);
            },{passive:true});
            document.addEventListener('touchmove',function(e){
                if(!start)return;var t=e.touches[0];
                if(!t||Math.abs(t.clientX-start.x)>12||Math.abs(t.clientY-start.y)>12){cancelLong();start=null;lastTap=0;}
            },{passive:true});
            document.addEventListener('touchcancel',function(){cancelLong();start=null;lastTap=0;},{passive:true});
            document.addEventListener('touchend',function(e){
                cancelLong();var s=start;start=null;
                if(!s||longPressed)return;
                var v=document.querySelector('video'),t=e.changedTouches[0],now=Date.now();
                if(!v||!onCanvas(e,t))return;
                if(now-lastTap<320){
                    var r=v.getBoundingClientRect();
                    v.currentTime=Math.max(0,Math.min(Number.isFinite(v.duration)?v.duration:Infinity,v.currentTime+(t.clientX<r.left+r.width/2?-10:10)));
                    lastTap=0;
                }else{
                    lastTap=now;
                    if(v.paused&&v.currentTime===0&&!v.__biliTextStarted)v.play().catch(function(){});
                }
            },{passive:true});
        })();
    """.trimIndent()

    fun layout(aspect: Float? = null): String {
        val heightVw = String.format(java.util.Locale.US, "%.2f",
            if (aspect != null) 100f / aspect.coerceIn(0.4f, 2.5f) else 56.25f)
        return """
        (function(){
            var video=document.querySelector('video');
            if(!video)return;
            var style=document.getElementById('biliTextLayoutFix');
            if(!style){
                style=document.createElement('style');style.id='biliTextLayoutFix';
                (document.head||document.documentElement).appendChild(style);
            }
            style.textContent='html,body{width:100%!important;height:${heightVw}vw!important;min-height:200px!important;margin:0!important;overflow:hidden!important}.gsl-wrap,.gsl-area{width:100%!important;height:100%!important;min-height:200px!important}video{display:block!important;width:100%!important;height:100%!important;object-fit:contain!important}';
            if(!video.__biliTextPlayBound){
                video.__biliTextPlayBound=true;
                video.addEventListener('play',function(){video.__biliTextStarted=true;});
            }
            if(window.__biliTextPrefs&&window.__biliTextPrefs.autoplay&&!video.__biliTextStarted)video.play().catch(function(){});
        })();
    """.trimIndent()
    }
}
