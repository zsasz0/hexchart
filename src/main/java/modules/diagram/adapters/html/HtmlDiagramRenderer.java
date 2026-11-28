package modules.diagram.adapters.html;

import modules.diagram.domain.DiagramFlow;
import modules.diagram.domain.DiagramHexagon;
import modules.diagram.domain.DiagramLink;
import modules.diagram.domain.DiagramModel;
import modules.diagram.domain.DiagramNode;

import java.util.List;
import java.util.stream.Collectors;

/** Renders a DiagramModel into a self-contained interactive HTML+CSS+SVG document. */
public final class HtmlDiagramRenderer {

    public String render(DiagramModel model) {
        StringBuilder sb = new StringBuilder();
        sb.append("<!doctype html>\n<html lang=\"en\">\n<head>\n<meta charset=\"utf-8\">\n");
        sb.append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1, viewport-fit=cover\">\n");
        sb.append("<title>").append(esc(model.title())).append("</title>\n<style>\n");
        sb.append(CSS);
        sb.append("</style>\n</head>\n<body>\n<main>\n");
        sb.append("<h1>").append(esc(model.heading())).append("</h1>\n");
        sb.append("<p class=\"lede\">").append(esc(model.lede())).append("</p>\n");

        sb.append("""
                <div class="views" role="group" aria-label="View">
                  <button id="vd" type="button" aria-pressed="true">Details</button>
                  <button id="vo" type="button" aria-pressed="false">Overview</button>
                </div>
                """);

        sb.append("<div id=\"detail\">\n");
        sb.append("""
                <div style="margin:0 0 14px"><div class="views" role="group" aria-label="Layout" style="margin:0"><button id="lv" type="button" aria-pressed="true">Vertical</button><button id="lh" type="button" aria-pressed="false">Horizontal</button></div><small id="hint" hidden style="margin-left:12px;color:var(--mut)">Drag the diagram or use the mouse wheel to move left to right.</small></div>
                <div class="legend">
                  <span class="ln"><i class="sw"></i>calls (arrow points to what is called)</span>
                  <span class="ln"><i class="sw d"></i>implements (hollow head points to the port)</span>
                  <span class="ln"><i class="sw p"></i>cross-module / cross-service call</span>
                  <span style="--c:var(--ad);--b:var(--adb)">Adapter to the outside world</span>
                  <span style="--c:var(--lk);--b:var(--lkb)">Adapter between modules (ACL)</span>
                  <span style="--c:var(--pt);--b:var(--ptb)">Port (interface owned by the core)</span>
                  <span style="--c:var(--cl);--b:var(--clb)">Core (domain and services)</span>
                  <span style="--c:var(--mut);--b:transparent">Placeholder or not wired</span>
                </div>
                """);

        sb.append("""
                <div class="scroll"><div class="diagram">
                <svg id="links" aria-hidden="true"><defs><marker id="ah" markerWidth="11" markerHeight="9" refX="10" refY="4.5" orient="auto" markerUnits="userSpaceOnUse"><path class="ah" style="stroke:none" d="M0,0L10,4.5L0,9z"/></marker><marker id="hh" markerWidth="13" markerHeight="11" refX="12" refY="5.5" orient="auto" markerUnits="userSpaceOnUse"><path class="hh" style="stroke-dasharray:none" d="M1,1L12,5.5L1,10z"/></marker><marker id="ch" markerWidth="14" markerHeight="12" refX="13" refY="6" orient="auto" markerUnits="userSpaceOnUse"><path class="ch" style="stroke:none" d="M0,0L13,6L0,12z"/></marker></defs></svg>
                  <div class="row heads">
                    <div>Driving adapters<small>start the call</small></div>
                    <div>Inbound ports<small>what the module offers</small></div>
                    <div>Hexagon<small>rules and use cases, no technology</small></div>
                    <div>Outbound ports<small>what the module needs</small></div>
                    <div>Driven adapters<small>carry out the call</small></div>
                  </div>
                """);

        List<DiagramHexagon> hexagons = model.hexagons();
        for (int i = 0; i < hexagons.size(); i++) {
            renderHexagon(sb, hexagons.get(i));
            if (i < hexagons.size() - 1) {
                String bridgeText = "microservices".equals(model.architectureKind())
                        ? "HTTP / REST across service boundary.<br>Consumer owns its client DTO and translation."
                        : "ordinary Java calls, no HTTP.<br>Consumer owns the ACL translation.";
                sb.append("  <div class=\"row bridge\"><div><span>").append(bridgeText).append("</span></div></div>\n");
            }
        }

        sb.append("</div></div>\n");

        if (!model.flows().isEmpty()) {
            sb.append("<h2>End-to-end request flows</h2>\n");
            for (DiagramFlow flow : model.flows()) {
                sb.append("<ol class=\"flow\">\n");
                for (DiagramFlow.Step step : flow.steps()) {
                    sb.append("  <li class=\"").append(esc(step.cssClass())).append("\">")
                            .append(esc(step.label())).append("</li>\n");
                }
                sb.append("</ol>\n");
            }
        }

        sb.append("""
                <h2>How to read it</h2>
                <div class="notes">
                  <p><b>Imports point inward.</b> An adapter imports the port it serves. The core never imports an adapter, even when the core starts the call.</p>
                  <p><b>The consumer owns the need.</b> Outbound ports are named and typed in the consumer's own vocabulary.</p>
                  <p><b>DTOs stay in adapters.</b> Technology shapes and mappers stay inside their adapter packages.</p>
                  <p><b>One place wires it all.</b> CompositionRoot creates the adapters and connects them.</p>
                </div>
                </div>
                """);

        renderOverview(sb, hexagons, model.architectureKind());
        sb.append("</main>\n<script>\n");
        sb.append("(function(){\n");
        sb.append("var L=").append(serializeLinks(model.links())).append(";\n");
        sb.append(JS_BODY);
        sb.append("})();\n</script>\n</body>\n</html>\n");
        return sb.toString();
    }

    private static void renderHexagon(StringBuilder sb, DiagramHexagon h) {
        sb.append("  <div class=\"mod\" id=\"mod_").append(esc(h.name())).append("\"><section class=\"row\">\n");
        sb.append("    <div class=\"hex\"></div>\n");

        renderColumn(sb, "c", h.driving(), "none");
        renderColumn(sb, "c in", h.inbound(), "none");

        sb.append("    <div class=\"c\">\n");
        sb.append("      <p class=\"title\">").append(esc(capitalize(h.name()))).append(" hexagon<small>")
                .append(esc(h.roleLabel())).append("</small></p>\n");
        if (h.core().isEmpty()) {
            sb.append("      <div class=\"k dim\"><i>no core classes detected</i></div>\n");
        } else {
            for (DiagramNode n : h.core()) {
                renderCard(sb, n);
            }
        }
        sb.append("    </div>\n");

        renderColumn(sb, "c out", h.outbound(), "none");
        renderColumn(sb, "c", h.driven(), "none");
        sb.append("  </section></div>\n");
    }

    private static void renderColumn(StringBuilder sb, String cls, List<DiagramNode> nodes, String emptyText) {
        sb.append("    <div class=\"").append(cls).append("\">\n");
        if (nodes.isEmpty()) {
            sb.append("      <div class=\"k dim\"><i>").append(esc(emptyText)).append("</i></div>\n");
        } else {
            for (DiagramNode n : nodes) {
                renderCard(sb, n);
            }
        }
        sb.append("    </div>\n");
    }

    private static void renderCard(StringBuilder sb, DiagramNode n) {
        sb.append("      <div id=\"").append(esc(n.id())).append("\" class=\"k ").append(esc(n.cssClass())).append("\">");
        sb.append("<b>").append(esc(n.name())).append("</b>");
        for (String m : n.methods()) {
            sb.append("<u>").append(esc(m)).append("</u>");
        }
        if (n.subtitle() != null && !n.subtitle().isBlank()) {
            String sub = esc(n.subtitle()).replace("\n", "<br>");
            sb.append("<i>").append(sub).append("</i>");
        }
        sb.append("</div>\n");
    }

    private static void renderOverview(StringBuilder sb, List<DiagramHexagon> hexagons, String archKind) {
        sb.append("<div id=\"overview\" hidden>\n  <div class=\"ov\">\n");
        for (int i = 0; i < hexagons.size(); i++) {
            DiagramHexagon h = hexagons.get(i);
            sb.append("    <div class=\"hx\"><b>").append(esc(capitalize(h.name()))).append("</b><small>")
                    .append(esc(h.roleLabel())).append("</small></div>\n");
            if (i < hexagons.size() - 1) {
                String label = "microservices".equals(archKind) ? "REST / HTTP" : "ACL";
                sb.append("    <div class=\"ovl\"><div class=\"k lk acl\"><b>").append(label)
                        .append("</b></div><div class=\"ar\"></div></div>\n");
            }
        }
        sb.append("  </div>\n");
        sb.append("  <p class=\"ovcap\">Zoomed out. Each hexagon is one module/service. Purple links show cross-hexagon communication.</p>\n");
        sb.append("</div>\n");
    }

    private static String serializeLinks(List<DiagramLink> links) {
        return "[" + links.stream()
                .map(l -> "[\"" + jsEsc(l.sourceId()) + "\",\"" + jsEsc(l.targetId()) + "\",\"" + jsEsc(l.kind()) + "\"]")
                .collect(Collectors.joining(",")) + "]";
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return "";
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    private static String jsEsc(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static final String CSS = """
            :root{--bg:#f2f5f7;--ink:#15232d;--mut:#5b6b77;--ad:#2a6ea6;--adb:#dcebf7;--pt:#b87a12;--ptb:#fbefd2;--cl:#2c7a58;--clb:#d7efe3;--hex:#eaf6f0;--lk:#6a4cc0;--lkb:#e9e2fa;box-sizing:border-box}
            @media (prefers-color-scheme:dark){:root:not([data-theme="light"]){--bg:#0e1820;--ink:#e4edf2;--mut:#95a6b2;--ad:#6db3ea;--adb:#16324a;--pt:#e3b04f;--ptb:#3a2c0d;--cl:#58c496;--clb:#143c2d;--hex:#11271f;--lk:#a995f0;--lkb:#2a2250}}
            *{box-sizing:border-box}
            body{margin:0;background:var(--bg);color:var(--ink);font:15px/1.5 "Avenir Next","Segoe UI",system-ui,sans-serif}
            main{max-width:1300px;margin:0 auto;padding:28px 18px 48px}
            h1{font-size:28px;line-height:1.15;margin:0 0 8px;letter-spacing:-.01em}
            .lede{max-width:72ch;color:var(--mut);margin:0 0 18px}
            .legend{display:flex;flex-wrap:wrap;gap:8px 18px;margin:0 0 18px;font-size:13px;color:var(--mut)}
            .legend span:not(.ln)::before{content:"";display:inline-block;width:14px;height:14px;border-radius:4px;margin-right:6px;vertical-align:-2px;border:2px solid var(--c);background:var(--b)}
            .scroll{overflow-x:auto;padding-bottom:6px;cursor:grab}
            .scroll.drag{cursor:grabbing;user-select:none}
            .diagram{min-width:1240px;padding-right:60px;position:relative}
            #links{position:absolute;inset:0;width:100%;height:100%;z-index:1;pointer-events:none;overflow:visible}
            #links path{fill:none;stroke:var(--mut);stroke-width:1.8}
            #links .impl{stroke-dasharray:6 4}
            #links .cross{stroke:var(--lk);stroke-width:2.8}
            #links .ah{fill:var(--mut)}
            #links .hh{fill:var(--bg);stroke:var(--mut);stroke-width:1.4}
            #links .ch{fill:var(--lk)}
            .sw{display:inline-block;width:34px;height:0;border-top:2px solid var(--mut);margin-right:6px;vertical-align:4px}
            .sw.d{border-top-style:dashed}
            .sw.p{border-top:3px solid var(--lk)}
            .row{display:grid;grid-template-columns:minmax(0,1.25fr) minmax(0,1fr) minmax(0,1.55fr) minmax(0,1fr) minmax(0,1.25fr);column-gap:70px;position:relative}
            .heads{margin-bottom:6px}
            .heads div{font-size:13px;line-height:1.3;font-weight:600}
            .heads small{display:block;font-weight:400;color:var(--mut)}
            .c{grid-row:1;position:relative;z-index:1;display:flex;flex-direction:column;justify-content:center;gap:8px;padding:16px 0}
            .c:nth-child(2){grid-column:1}.c:nth-child(3){grid-column:2}.c:nth-child(4){grid-column:3}.c:nth-child(5){grid-column:4}.c:nth-child(6){grid-column:5}
            .hex{grid-row:1;grid-column:2/5;z-index:0;position:relative;background:var(--cl);clip-path:polygon(6% 0,94% 0,100% 50%,94% 100%,6% 100%,0 50%)}
            .hex::before{content:"";position:absolute;inset:2.5px;background:var(--hex);clip-path:polygon(6% 0,94% 0,100% 50%,94% 100%,6% 100%,0 50%)}
            .k{border-radius:8px;padding:7px 10px;font-size:12px;line-height:1.35;background:var(--b);border:1.5px solid var(--c)}
            .k b{display:block;font:600 12px/1.3 ui-monospace,"SF Mono",Menlo,Consolas,monospace;word-break:break-word}
            .k i{display:block;font-style:normal;color:var(--mut)}
            .k u{display:block;text-decoration:none;font:11.5px/1.4 ui-monospace,"SF Mono",Menlo,Consolas,monospace;margin-top:2px;word-break:break-word}
            .ad{--c:var(--ad);--b:var(--adb)}
            .pt{--c:var(--pt);--b:var(--ptb)}
            .cl{--c:var(--cl);--b:var(--clb)}
            .lk{--c:var(--lk);--b:var(--lkb)}
            .dim{--c:var(--mut);--b:transparent;border-style:dashed}
            .in .pt{margin-left:-14px}
            .out .pt{margin-right:-14px}
            .acl{border-width:2.5px}
            .title{text-align:center;font-weight:700;font-size:14px;margin:0 0 2px}
            .title small{display:block;font-weight:400;font-size:12px;color:var(--mut)}
            .bridge{height:76px}
            .bridge>div{position:relative;grid-row:1;grid-column:2/5;display:flex;align-items:center;justify-content:center;z-index:2}
            .bridge span{background:var(--lkb);border:1.5px solid var(--lk);border-radius:999px;padding:3px 12px;font-size:12px;text-align:center}
            h2{font-size:18px;margin:30px 0 10px}
            .flow{list-style:none;margin:0 0 10px;padding:0;display:flex;flex-wrap:wrap;gap:6px 4px;align-items:center}
            .flow li{font:600 12px/1.3 ui-monospace,"SF Mono",Menlo,Consolas,monospace;padding:4px 9px;border-radius:999px;background:var(--b);border:1.5px solid var(--c)}
            .flow li:not(:last-child)::after{content:"\\25B8";margin-left:8px;color:var(--mut);font-weight:400}
            .notes{display:grid;grid-template-columns:repeat(auto-fit,minmax(260px,1fr));gap:12px 22px;margin-top:6px}
            .notes p{margin:0;color:var(--mut);font-size:14px}
            .notes b{color:var(--ink)}
            [hidden]{display:none!important}
            .views{display:inline-flex;border:1.5px solid var(--ink);border-radius:999px;overflow:hidden;margin:0 0 20px}
            .views button{font:inherit;font-size:13px;font-weight:600;background:transparent;color:var(--ink);border:0;padding:8px 20px;cursor:pointer}
            .views button[aria-pressed="true"]{background:var(--ink);color:var(--bg)}
            .ov{display:flex;align-items:center;max-width:1180px;margin:34px auto 12px;padding:0 4px}
            .hx{position:relative;flex:0 0 190px;height:170px;display:grid;place-content:center;text-align:center;background:var(--cl);clip-path:polygon(25% 0,75% 0,100% 50%,75% 100%,25% 100%,0 50%)}
            .hx::before{content:"";position:absolute;inset:3px;background:var(--hex);clip-path:polygon(25% 0,75% 0,100% 50%,75% 100%,25% 100%,0 50%)}
            .hx b,.hx small{position:relative}
            .hx b{font-size:22px;letter-spacing:-.01em}
            .hx small{color:var(--mut);font-size:13px}
            .ovl{flex:1 1 150px;min-width:130px;display:flex;flex-direction:column;align-items:center;gap:10px;padding:0 6px}
            .ovl .k{text-align:center;font-size:13px;min-width:120px}
            .ovl .ar{position:relative;width:100%;border-top:3px solid var(--lk)}
            .ovl .ar::after{content:"";position:absolute;right:-1px;top:-9px;border:8px solid transparent;border-left:13px solid var(--lk);border-right:0}
            .ovcap{text-align:center;color:var(--mut);max-width:62ch;margin:18px auto 0}
            .mod{display:contents}
            .mh{display:none}
            .diagram.h{display:flex;gap:90px;align-items:stretch;width:max-content;min-width:0;padding-bottom:56px}
            .diagram.h>.heads{display:none}
            .diagram.h .mod{display:flex;flex-direction:column;flex:0 0 1100px}
            .diagram.h .mod>.mh{display:grid}
            .diagram.h .mod>section{flex:1}
            .diagram.h .bridge{display:none}
            """;

    private static final String JS_BODY = """
            var svg=document.getElementById("links"),box=svg.parentElement,NS="http://www.w3.org/2000/svg";
            function R(id){var el=document.getElementById(id);if(!el)return null;var b=el.getBoundingClientRect(),o=box.getBoundingClientRect();
            return{l:b.left-o.left,r:b.right-o.left,t:b.top-o.top,b:b.bottom-o.top,cx:(b.left+b.right)/2-o.left,cy:(b.top+b.bottom)/2-o.top};}
            function add(d,cls,m){var p=document.createElementNS(NS,"path");p.setAttribute("d",d);p.setAttribute("data-l","1");if(cls)p.setAttribute("class",cls);p.setAttribute("marker-end","url(#"+m+")");svg.appendChild(p);}
            var H=false;
            function draw(){
            Array.prototype.slice.call(svg.querySelectorAll("path[data-l]")).forEach(function(p){svg.removeChild(p);});
            var out={},inn={};
            L.forEach(function(k){if(k[2]=="cross")return;var a=k[0]+"|"+(k[2]=="impl"?"l":"r"),b=k[1]+"|"+(k[2]=="impl"?"r":"l");out[a]=(out[a]||0)+1;inn[b]=(inn[b]||0)+1;});
            var oi={},ii={},crossIdx=0;
            L.forEach(function(k){
            var A=R(k[0]),B=R(k[1]);if(!A||!B)return;
            var t=k[2];
            if(t=="cross"){
              var off=(crossIdx++)*10;
              if(!H){
                var mx=Math.max(A.r,B.r)+18+off;
                var midY=(A.cy+B.cy)/2;
                add("M"+A.r+","+A.cy+" H"+mx+" V"+midY+" H"+(B.l-24-off)+" V"+B.cy+" H"+(B.l-1),"cross","ch");
              }else{
                var my=Math.max(A.b,B.b)+22+off;
                add("M"+A.cx+","+A.b+" V"+my+" H"+B.cx+" V"+(B.b+1),"cross","ch");
              }
              return;
            }
            var side=t=="impl"?"l":"r",bs=t=="impl"?"r":"l";
            var ka=k[0]+"|"+side,kb=k[1]+"|"+bs;oi[ka]=(oi[ka]||0)+1;ii[kb]=(ii[kb]||0)+1;
            var ya=A.cy+(oi[ka]-(out[ka]+1)/2)*7,yb=B.cy+(ii[kb]-(inn[kb]+1)/2)*7;
            var x1=t=="impl"?A.l:A.r,x2=t=="impl"?B.r:B.l,dx=(x2-x1)/2;
            add("M"+x1+","+ya+" C"+(x1+dx)+","+ya+" "+(x2-dx)+","+yb+" "+x2+","+yb,t=="impl"?"impl":"",t=="impl"?"hh":"ah");
            });}
            var hd=document.querySelector(".diagram>.heads");
            document.querySelectorAll(".mod").forEach(function(m){var c=hd.cloneNode(true);c.classList.add("mh");m.insertBefore(c,m.firstChild);});
            draw();
            if(window.ResizeObserver)new ResizeObserver(draw).observe(box);
            window.addEventListener("resize",draw);window.addEventListener("load",draw);
            if(document.fonts&&document.fonts.ready)document.fonts.ready.then(draw);
            var D=document.getElementById("detail"),O=document.getElementById("overview"),bd=document.getElementById("vd"),bo=document.getElementById("vo");
            function show(d){D.hidden=!d;O.hidden=d;bd.setAttribute("aria-pressed",d);bo.setAttribute("aria-pressed",!d);if(d)draw();}
            bd.onclick=function(){show(true);};bo.onclick=function(){show(false);};
            var Dg=document.querySelector(".diagram"),SC=document.querySelector(".scroll"),lv=document.getElementById("lv"),lh=document.getElementById("lh"),hint=document.getElementById("hint");
            function lay(h){H=h;Dg.classList.toggle("h",h);lv.setAttribute("aria-pressed",!h);lh.setAttribute("aria-pressed",h);hint.hidden=!h;SC.scrollLeft=0;draw();}
            lv.onclick=function(){lay(false);};lh.onclick=function(){lay(true);};
            var dr=null;
            SC.addEventListener("mousedown",function(e){if(e.button===0)dr={x:e.clientX,l:SC.scrollLeft,m:false};});
            window.addEventListener("mousemove",function(e){if(!dr)return;var dx=e.clientX-dr.x;if(!dr.m&&Math.abs(dx)>4){dr.m=true;SC.classList.add("drag");}if(dr.m){SC.scrollLeft=dr.l-dx;e.preventDefault();}});
            window.addEventListener("mouseup",function(){dr=null;SC.classList.remove("drag");});
            """;
}
