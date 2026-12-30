package esikatselu;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.canvas.CanvasRenderingContext2D;
import org.teavm.jso.dom.html.HTMLCanvasElement;

/** Selaimen toiminnot, joita android-korvike tarvitsee. */
public final class Js {
    @JSFunctor public interface Call extends JSObject { void run(); }
    @JSFunctor public interface Text extends JSObject { void accept(String s); }
    @JSFunctor public interface Pointer extends JSObject { void on(int type, int id, double x, double y); }

    @JSBody(params = {"w", "h"}, script = "var c=document.createElement('canvas');c.width=w;c.height=h;return c;")
    public static native HTMLCanvasElement canvas(int w, int h);
    @JSBody(params = "c", script = "return c.getContext('2d');")
    public static native CanvasRenderingContext2D context(HTMLCanvasElement c);
    @JSBody(params = {"c", "x", "y", "w", "h", "r"}, script = "c.beginPath();c.roundRect(x,y,w,h,Math.max(0,Math.min(r,w/2,h/2)));")
    public static native void roundRect(CanvasRenderingContext2D c, float x, float y, float w, float h, float r);
    @JSBody(params = {"c", "x", "y", "a", "b"}, script = "c.beginPath();c.ellipse(x,y,a,b,0,0,Math.PI*2);")
    public static native void ellipse(CanvasRenderingContext2D c, float x, float y, float a, float b);
    @JSBody(params = {"c", "a", "b", "x", "y"}, script = "c.quadraticCurveTo(a,b,x,y);")
    public static native void quad(CanvasRenderingContext2D c, float a, float b, float x, float y);
    @JSBody(params = {"c", "w", "h"}, script = "c.beginPath();c.rect(0,0,w,h);c.clip();")
    public static native void clip(CanvasRenderingContext2D c, float w, float h);
    @JSBody(params = {"c", "h", "a", "b"}, script = "if(a===b){c.fillStyle=a;}else{var g=c.createLinearGradient(0,0,0,h);g.addColorStop(0,a);g.addColorStop(1,b);c.fillStyle=g;}c.fill();")
    public static native void fillGradient(CanvasRenderingContext2D c, float h, String a, String b);
    @JSBody(params = {"c", "d", "color"}, script = "c.fillStyle=color;c.fill(new Path2D(d));")
    public static native void fillPath(CanvasRenderingContext2D c, String d, String color);
    @JSBody(params = {"c", "s", "x", "y", "font", "color", "align"}, script = "c.font=font;c.fillStyle=color;c.textAlign=align;c.fillText(s,x,y);")
    public static native void text(CanvasRenderingContext2D c, String s, float x, float y, String font, String color, String align);
    @JSBody(params = {"c", "i", "x", "y", "a"}, script = "var g=c.globalAlpha;c.globalAlpha=g*a;c.drawImage(i,x,y);c.globalAlpha=g;")
    public static native void image(CanvasRenderingContext2D c, HTMLCanvasElement i, float x, float y, double a);

    @JSBody(params = {"font", "s"}, script = "var m=window.__m||(window.__m=document.createElement('canvas').getContext('2d'));m.font=font;return m.measureText(s).width;")
    public static native float width(String font, String s);
    @JSBody(params = {"font", "s"}, script = "var m=window.__m||(window.__m=document.createElement('canvas').getContext('2d'));m.font=font;return m.measureText(s).actualBoundingBoxAscent;")
    public static native float ascent(String font, String s);
    @JSBody(params = {"font", "s"}, script = "var m=window.__m||(window.__m=document.createElement('canvas').getContext('2d'));m.font=font;return m.measureText(s).actualBoundingBoxDescent;")
    public static native float descent(String font, String s);

    @JSBody(params = {"f", "ms"}, script = "return setTimeout(f,ms);")
    public static native int timeout(Call f, int ms);
    @JSBody(params = "id", script = "clearTimeout(id);")
    public static native void clearTimeout(int id);
    @JSBody(params = "f", script = "requestAnimationFrame(function(){f();});")
    public static native void frame(Call f);

    // Tallennus toimii myös silloin, kun selain estää localStoragen.
    @JSBody(params = "k", script = "var m=window.__s||(window.__s={});if(k in m)return m[k];try{return localStorage.getItem(k);}catch(e){return null;}")
    public static native String load(String k);
    @JSBody(params = {"k", "v"}, script = "var m=window.__s||(window.__s={});m[k]=v;try{if(v===null)localStorage.removeItem(k);else localStorage.setItem(k,v);}catch(e){}")
    public static native void store(String k, String v);

    @JSBody(params = "url", script = "window.open(url,'_blank','noopener');")
    public static native void open(String url);
    @JSBody(params = {"url", "f"}, script = "fetch(url,{headers:{Accept:'application/vnd.github+json'}}).then(function(r){"
            + "if(r.status===404)return f('404');if(!r.ok)return f('');"
            + "return r.json().then(function(j){var u='';(j.assets||[]).forEach(function(a){if(!u&&/\\.apk$/.test(a.browser_download_url))u=a.browser_download_url;});"
            + "f(j.tag_name+'\\n'+(u||j.html_url));});}).catch(function(){f('');});")
    public static native void latestRelease(String url, Text f);

    @JSBody(params = {"landscape", "locked", "note"}, script = "var s=document.getElementById('stage');s.className=landscape?'landscape':'portrait';"
            + "document.getElementById('rotate').disabled=locked;document.getElementById('note').textContent=note;")
    public static native void frameState(boolean landscape, boolean locked, String note);
    /** Sovittaa näytön ikkunaan ja palauttaa tiheyden (laitepikseliä / dp). */
    @JSBody(params = {"w", "h"}, script = "var k=Math.min(1,(innerWidth-40-24-116-22)/w,(innerHeight-40-22)/h);k=Math.max(k,0.35);"
            + "var c=document.getElementById('screen'),d=k*Math.max(1,window.devicePixelRatio||1);"
            + "c.width=Math.round(w*d);c.height=Math.round(h*d);c.style.width=w*k+'px';c.style.height=h*k+'px';return d;")
    public static native float fit(int w, int h);
    @JSBody(params = {}, script = "return document.getElementById('screen');")
    public static native HTMLCanvasElement screen();
    @JSBody(params = {"p", "rotate", "resize", "back", "leave"}, script = "var c=document.getElementById('screen');"
            + "function at(t){return function(e){var r=c.getBoundingClientRect(),k=c.width/r.width;"
            + "if(t===0){if(e.button)return;try{c.setPointerCapture(e.pointerId);}catch(x){}c.focus();}"
            + "p(t,e.pointerId,(e.clientX-r.left)*k,(e.clientY-r.top)*k);};}"
            + "c.addEventListener('pointerdown',at(0));c.addEventListener('pointermove',at(1));"
            + "c.addEventListener('pointerup',at(2));c.addEventListener('pointercancel',at(3));"
            + "c.addEventListener('wheel',function(e){e.preventDefault();p(4,0,0,e.deltaY*(c.width/c.getBoundingClientRect().width));},{passive:false});"
            + "document.getElementById('rotate').addEventListener('click',function(){rotate();});"
            + "addEventListener('resize',function(){resize();});addEventListener('pagehide',function(){leave();});"
            + "addEventListener('keydown',function(e){if(e.key==='Escape')back();});")
    public static native void listen(Pointer p, Call rotate, Call resize, Call back, Call leave);
}
