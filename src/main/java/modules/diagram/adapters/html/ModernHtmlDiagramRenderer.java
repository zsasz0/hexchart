package modules.diagram.adapters.html;

import modules.diagram.domain.ComponentDescription;
import modules.diagram.domain.DiagramFlow;
import modules.diagram.domain.DiagramHexagon;
import modules.diagram.domain.DiagramLink;
import modules.diagram.domain.DiagramModel;
import modules.diagram.domain.DiagramNode;
import modules.diagram.domain.ProjectDescriptions;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Modern interactive HTML+CSS+SVG renderer:
 * - Ports docked on the hexagon boundary
 * - Hover card / click flow pill to trace paths and dim unrelated links
 * - Edge type toggles (Calls / Implements / Cross-hexagon)
 * - Compact / Detailed card toggle and live search filter
 * - Dedicated inter-hexagon bus lanes for purple cross-module / cross-service links
 */
public final class ModernHtmlDiagramRenderer {

    public String render(DiagramModel model) {
        StringBuilder sb = new StringBuilder();
        sb.append("<!doctype html>\n<html lang=\"en\">\n<head>\n<meta charset=\"utf-8\">\n");
        sb.append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1, viewport-fit=cover\">\n");
        sb.append("<title>").append(esc(model.title())).append("</title>\n<style>\n");
        sb.append(CSS);
        sb.append("</style>\n</head>\n<body>\n<main>\n");
        sb.append("<header class=\"topbar\">\n<div>\n");
        sb.append("<h1>").append(esc(model.heading())).append("</h1>\n");
        sb.append("<p class=\"lede\">").append(esc(model.lede())).append("</p>\n");
        sb.append("</div>\n</header>\n");

        sb.append("""
                <div class="toolbar">
                  <div class="views" role="group" aria-label="View">
                    <button id="vd" type="button" aria-pressed="true">Details</button>
                    <button id="vo" type="button" aria-pressed="false">Overview</button>
                  </div>
                  <div id="detailControls" class="controls">
                    <div class="views" role="group" aria-label="Layout">
                      <button id="lv" type="button" aria-pressed="true">Vertical</button>
                      <button id="lh" type="button" aria-pressed="false">Horizontal</button>
                      <button id="lc" type="button" aria-pressed="false">Cluster 2D</button>
                    </div>
                    <div class="views" role="group" aria-label="Density">
                      <button id="dc" type="button" aria-pressed="false">Compact</button>
                      <button id="dd" type="button" aria-pressed="true">Detailed</button>
                    </div>
                    <div class="filters" role="group" aria-label="Links">
                      <label class="chip"><input type="checkbox" id="fCall" checked><span>Calls</span></label>
                      <label class="chip"><input type="checkbox" id="fImpl" checked><span>Implements</span></label>
                      <label class="chip"><input type="checkbox" id="fCross" checked><span>Cross-hexagon</span></label>
                    </div>
                    <input id="searchBox" class="search" type="search" placeholder="Filter ports or classes..." aria-label="Filter components">
                    <button id="inspectBtn" class="chip-btn" type="button" aria-pressed="false" title="Open architecture inspector">ⓘ Inspector</button>
                  </div>
                </div>
                """);

        sb.append("<div id=\"detail\">\n");
        sb.append("<div id=\"pathBanner\" class=\"path-banner\" hidden><span>Selected path:</span><div id=\"pathSteps\" class=\"path-steps\"></div><button id=\"clearPath\" type=\"button\">Clear</button></div>\n");
        sb.append("""
                <div class="legend">
                  <span class="ln"><i class="sw"></i>calls</span>
                  <span class="ln"><i class="sw d"></i>implements</span>
                  <span class="ln"><i class="sw p"></i>cross-hexagon (ACL / REST)</span>
                  <span style="--c:var(--ad);--b:var(--adb)">Adapter</span>
                  <span style="--c:var(--lk);--b:var(--lkb)">ACL Adapter</span>
                  <span style="--c:var(--pt);--b:var(--ptb)">Port (boundary)</span>
                  <span style="--c:var(--cl);--b:var(--clb)">Core</span>
                  <span style="--c:var(--mut);--b:transparent">Placeholder</span>
                </div>
                """);

        sb.append("""
                <div class="scroll"><div id="canvasToolbar" class="canvas-toolbar" hidden><button id="zOut" type="button" title="Zoom out">-</button><span id="zLbl">100%</span><button id="zIn" type="button" title="Zoom in">+</button><button id="zFit" type="button" title="Fit to screen">Fit</button><small>Drag background to pan · Drag hexagon header to move · Scroll to zoom</small></div><div class="diagram">
                <svg id="links" aria-hidden="true"><defs><marker id="ah" markerWidth="9" markerHeight="7" refX="8" refY="3.5" orient="auto" markerUnits="userSpaceOnUse"><path class="ah" style="stroke:none" d="M0,0.5L8.5,3.5L0,6.5z"/></marker><marker id="hh" markerWidth="11" markerHeight="9" refX="10" refY="4.5" orient="auto" markerUnits="userSpaceOnUse"><path class="hh" style="stroke-dasharray:none" d="M1,1L10,4.5L1,8z"/></marker><marker id="ch" markerWidth="11" markerHeight="9" refX="10" refY="4.5" orient="auto" markerUnits="userSpaceOnUse"><path class="ch" style="stroke:none" d="M0,0.5L10.5,4.5L0,8.5z"/></marker></defs></svg>
                  <div class="row heads">
                    <div>Driving adapters<small>start the call</small></div>
                    <div>Inbound ports<small>left facet of hexagon</small></div>
                    <div>Hexagon core<small>rules &amp; use cases</small></div>
                    <div>Outbound ports<small>right facet of hexagon</small></div>
                    <div>Driven adapters<small>carry out the call</small></div>
                  </div>
                """);

        List<DiagramHexagon> hexagons = model.hexagons();
        for (int i = 0; i < hexagons.size(); i++) {
            renderHexagon(sb, hexagons.get(i));
            if (i < hexagons.size() - 1) {
                String bridgeText = "microservices".equals(model.architectureKind())
                        ? "HTTP / REST across service boundary — consumer owns DTO &amp; translation"
                        : "In-process ACL boundary — consumer owns the translation";
                sb.append("  <div class=\"row bridge\"><div><span>").append(bridgeText).append("</span></div></div>\n");
            }
        }

        sb.append("</div></div>\n");

        if (!model.flows().isEmpty()) {
            sb.append("<h2>End-to-end request flows <small class=\"subhint\">(click a flow to trace it in the diagram)</small></h2>\n");
            for (int fi = 0; fi < model.flows().size(); fi++) {
                DiagramFlow flow = model.flows().get(fi);
                String names = flow.steps().stream().map(DiagramFlow.Step::label).collect(Collectors.joining(","));
                sb.append("<ol class=\"flow\" data-flow=\"").append(esc(names)).append("\" tabindex=\"0\">\n");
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
                  <p><b>Hover any card</b> to highlight its incoming and outgoing connections and dim unrelated links.</p>
                  <p><b>Ports sit on the hexagon boundary.</b> Inbound ports on the left facet, outbound ports on the right facet.</p>
                  <p><b>Click a request flow</b> above to highlight that end-to-end path across hexagons.</p>
                  <p><b>Imports point inward.</b> Cores never import adapters or other modules directly.</p>
                </div>
                </div>
                """);

        renderOverview(sb, hexagons, model.architectureKind());
        sb.append("""
                <aside id="inspectorPanel" class="inspector" hidden aria-label="Architecture Inspector">
                  <div class="insp-head">
                    <div>
                      <span id="inspBadge" class="insp-badge"></span>
                      <h3 id="inspTitle">Inspector</h3>
                    </div>
                    <button id="inspClose" type="button" class="insp-close" aria-label="Close inspector">&times;</button>
                  </div>
                  <div id="inspBody" class="insp-body"></div>
                </aside>
                """);
        sb.append("</main>\n<script>\n");
        sb.append("(function(){\n");
        sb.append("var L=").append(serializeLinks(model.links())).append(";\n");
        sb.append("var HD=").append(serializeHexagons(hexagons, model.architectureKind(), model.descriptions())).append(";\n");
        sb.append(JS_BODY);
        sb.append("})();\n</script>\n</body>\n</html>\n");
        return sb.toString();
    }

    private static void renderHexagon(StringBuilder sb, DiagramHexagon h) {
        sb.append("  <div class=\"mod\" id=\"mod_").append(esc(h.name())).append("\"><section class=\"row\">\n");
        sb.append("    <div class=\"hex\"><svg class=\"hexs\" viewBox=\"0 0 100 100\" preserveAspectRatio=\"none\" aria-hidden=\"true\"><polygon points=\"7,1 93,1 99.5,50 93,99 7,99 0.5,50\"/></svg></div>\n");

        renderColumn(sb, "c", h.driving(), "none");
        renderColumn(sb, "c in", h.inbound(), "none");

        sb.append("    <div class=\"c core-col\">\n");
        sb.append("      <p class=\"title\">").append(esc(capitalize(h.name()))).append(" hexagon ")
                .append("<button type=\"button\" class=\"info-btn hex-info\" data-hex=\"").append(esc(h.name()))
                .append("\" title=\"Inspect ").append(esc(capitalize(h.name()))).append(" hexagon\" aria-label=\"Inspect ")
                .append(esc(capitalize(h.name()))).append(" hexagon\">&#9432;</button><small>")
                .append(esc(h.roleLabel())).append("</small></p>\n");
        if (h.core().isEmpty()) {
            sb.append("      <div class=\"k dim\"><i>no core classes detected</i></div>\n");
        } else {
            sb.append("      <div class=\"k cl core-summary\" data-hex=\"").append(esc(h.name())).append("\">")
                    .append("<div class=\"k-head\"><b>Core (").append(h.core().size()).append(")</b>")
                    .append("<button type=\"button\" class=\"info-btn hex-info\" data-hex=\"").append(esc(h.name()))
                    .append("\" title=\"Inspect ").append(esc(capitalize(h.name()))).append(" hexagon\" aria-label=\"Inspect ")
                    .append(esc(capitalize(h.name()))).append(" hexagon\">&#9432;</button></div>")
                    .append("<i>services &amp; domain (click to expand)</i></div>\n");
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
        sb.append("      <div id=\"").append(esc(n.id())).append("\" data-name=\"").append(esc(n.name()))
                .append("\" class=\"k ").append(esc(n.cssClass())).append("\">");
        sb.append("<div class=\"k-head\"><b>").append(esc(n.name())).append("</b>")
                .append("<button type=\"button\" class=\"info-btn card-info\" data-node-id=\"").append(esc(n.id()))
                .append("\" title=\"Inspect ").append(esc(n.name())).append("\" aria-label=\"Inspect ")
                .append(esc(n.name())).append("\">&#9432;</button></div>");
        boolean hasDetails = !n.methods().isEmpty() || (n.subtitle() != null && !n.subtitle().isBlank());
        if (hasDetails) {
            sb.append("<div class=\"det\">");
            for (String m : n.methods()) {
                sb.append("<u>").append(esc(m)).append("</u>");
            }
            if (n.subtitle() != null && !n.subtitle().isBlank()) {
                String sub = esc(n.subtitle()).replace("\n", "<br>");
                sb.append("<i>").append(sub).append("</i>");
            }
            sb.append("</div>");
        }
        sb.append("</div>\n");
    }

    private static void renderOverview(StringBuilder sb, List<DiagramHexagon> hexagons, String archKind) {
        sb.append("<div id=\"overview\" hidden>\n  <div class=\"ov\">\n");
        for (int i = 0; i < hexagons.size(); i++) {
            DiagramHexagon h = hexagons.get(i);
            sb.append("    <div class=\"hx\"><b>").append(esc(capitalize(h.name()))).append("</b><small>")
                    .append(esc(h.roleLabel())).append("</small>")
                    .append("<button type=\"button\" class=\"info-btn hex-info ov-info\" data-hex=\"").append(esc(h.name()))
                    .append("\" title=\"Inspect ").append(esc(capitalize(h.name()))).append(" hexagon\" aria-label=\"Inspect ")
                    .append(esc(capitalize(h.name()))).append(" hexagon\">&#9432;</button></div>\n");
            if (i < hexagons.size() - 1) {
                String label = "microservices".equals(archKind) ? "REST / HTTP" : "ACL";
                sb.append("    <div class=\"ovl\"><div class=\"k lk acl\"><b>").append(label)
                        .append("</b></div><div class=\"ar\"></div></div>\n");
            }
        }
        sb.append("  </div>\n");
        sb.append("  <p class=\"ovcap\">Zoomed out. Each hexagon is one module/service. Purple arrows show cross-hexagon calls.</p>\n");
        sb.append("</div>\n");
    }

    private static String serializeLinks(List<DiagramLink> links) {
        return "[" + links.stream()
                .map(l -> "[\"" + jsEsc(l.sourceId()) + "\",\"" + jsEsc(l.targetId()) + "\",\"" + jsEsc(l.kind()) + "\"]")
                .collect(Collectors.joining(",")) + "]";
    }

    private static String serializeHexagons(List<DiagramHexagon> hexagons, String archKind, ProjectDescriptions descriptions) {
        ProjectDescriptions descs = descriptions == null ? ProjectDescriptions.EMPTY : descriptions;
        String hexArray = hexagons.stream().map(h -> "{"
                + "\"name\":\"" + jsEsc(h.name()) + "\","
                + "\"title\":\"" + jsEsc(capitalize(h.name())) + "\","
                + "\"roleLabel\":\"" + jsEsc(h.roleLabel()) + "\","
                + "\"desc\":" + serializeDesc(descs.forHexagon(h.name())) + ","
                + "\"driving\":" + serializeNodes(h.driving(), descs) + ","
                + "\"inbound\":" + serializeNodes(h.inbound(), descs) + ","
                + "\"core\":" + serializeNodes(h.core(), descs) + ","
                + "\"outbound\":" + serializeNodes(h.outbound(), descs) + ","
                + "\"driven\":" + serializeNodes(h.driven(), descs)
                + "}").collect(Collectors.joining(","));
        return "{\"archKind\":\"" + jsEsc(archKind) + "\",\"hexagons\":[" + hexArray + "]}";
    }

    private static String serializeNodes(List<DiagramNode> nodes, ProjectDescriptions descs) {
        return "[" + nodes.stream().map(n -> "{"
                + "\"id\":\"" + jsEsc(n.id()) + "\","
                + "\"name\":\"" + jsEsc(n.name()) + "\","
                + "\"css\":\"" + jsEsc(n.cssClass()) + "\","
                + "\"subtitle\":\"" + jsEsc(n.subtitle()) + "\","
                + "\"desc\":" + serializeDesc(descs.forComponent(n.id())) + ","
                + "\"methods\":[" + n.methods().stream().map(m -> "\"" + jsEsc(m) + "\"").collect(Collectors.joining(",")) + "]"
                + "}").collect(Collectors.joining(",")) + "]";
    }

    private static String serializeDesc(ComponentDescription d) {
        ComponentDescription safe = d == null ? ComponentDescription.EMPTY : d;
        return "{\"role\":\"" + jsEsc(safe.role()) + "\","
                + "\"description\":\"" + jsEsc(safe.description()) + "\","
                + "\"offers\":\"" + jsEsc(safe.offers()) + "\","
                + "\"requests\":\"" + jsEsc(safe.requests()) + "\"}";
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
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t")
                .replace("<", "\\u003c");
    }

    private static final String CSS = """
            :root{--bg:#f4f7f9;--ink:#15232d;--mut:#5b6b77;--ad:#2a6ea6;--adb:#dcebf7;--pt:#b87a12;--ptb:#fbefd2;--cl:#2c7a58;--clb:#d7efe3;--hex:#eaf6f0;--lk:#6a4cc0;--lkb:#e9e2fa;box-sizing:border-box}
            @media (prefers-color-scheme:dark){:root:not([data-theme="light"]){--bg:#0e1820;--ink:#e4edf2;--mut:#95a6b2;--ad:#6db3ea;--adb:#16324a;--pt:#e3b04f;--ptb:#3a2c0d;--cl:#58c496;--clb:#143c2d;--hex:#11271f;--lk:#a995f0;--lkb:#2a2250}}
            *{box-sizing:border-box}
            body{margin:0;background:var(--bg);color:var(--ink);font:15px/1.5 "Avenir Next","Segoe UI",system-ui,sans-serif}
            main{max-width:1360px;margin:0 auto;padding:24px 18px 48px}
            h1{font-size:28px;line-height:1.15;margin:0 0 6px;letter-spacing:-.01em}
            .lede{max-width:74ch;color:var(--mut);margin:0 0 16px}
            .toolbar{display:flex;flex-wrap:wrap;align-items:center;gap:12px 16px;margin:0 0 18px}
            .controls{display:flex;flex-wrap:wrap;align-items:center;gap:10px 14px}
            .views{display:inline-flex;border:1.5px solid var(--ink);border-radius:999px;overflow:hidden}
            .views button{font:inherit;font-size:13px;font-weight:600;background:transparent;color:var(--ink);border:0;padding:7px 16px;cursor:pointer}
            .views button[aria-pressed="true"]{background:var(--ink);color:var(--bg)}
            .filters{display:inline-flex;flex-wrap:wrap;gap:6px}
            .chip{display:inline-flex;align-items:center;gap:5px;padding:5px 11px;border-radius:999px;border:1.5px solid var(--mut);font-size:12.5px;cursor:pointer;user-select:none}
            .chip input{margin:0;accent-color:var(--lk)}
            .search{font:inherit;font-size:13px;padding:6px 12px;border-radius:999px;border:1.5px solid var(--mut);background:var(--bg);color:var(--ink);min-width:210px}
            .legend{display:flex;flex-wrap:wrap;gap:8px 16px;margin:0 0 16px;font-size:13px;color:var(--mut)}
            .legend span:not(.ln)::before{content:"";display:inline-block;width:13px;height:13px;border-radius:4px;margin-right:6px;vertical-align:-2px;border:2px solid var(--c);background:var(--b)}
            .scroll{overflow-x:auto;padding-bottom:8px;cursor:grab}
            .scroll.drag{cursor:grabbing;user-select:none}
            .diagram{min-width:1260px;padding-right:64px;position:relative}
            #links{position:absolute;inset:0;width:100%;height:100%;z-index:2;pointer-events:none;overflow:visible}
            #links path{fill:none;stroke:var(--mut);stroke-width:1.8;stroke-linecap:round;transition:opacity .15s,stroke-width .15s}
            #links .impl{stroke-dasharray:6 4}
            #links .cross{stroke:var(--lk);stroke-width:2.8}
            #links path.fade{opacity:.12}
            #links path.glow{stroke-width:3.2;opacity:1}
            #links .ah{fill:var(--mut)}
            #links .hh{fill:var(--bg);stroke:var(--mut);stroke-width:1.4}
            #links .ch{fill:var(--lk)}
            .sw{display:inline-block;width:30px;height:0;border-top:2px solid var(--mut);margin-right:6px;vertical-align:4px}
            .sw.d{border-top-style:dashed}
            .sw.p{border-top:3px solid var(--lk)}
            .row{display:grid;grid-template-columns:minmax(0,1.25fr) minmax(0,1fr) minmax(0,1.55fr) minmax(0,1fr) minmax(0,1.25fr);column-gap:70px;position:relative}
            .heads{margin-bottom:6px}
            .heads div{font-size:13px;line-height:1.3;font-weight:600}
            .heads small{display:block;font-weight:400;color:var(--mut)}
            .c{grid-row:1;position:relative;z-index:3;display:flex;flex-direction:column;justify-content:center;gap:8px;padding:20px 0}
            .c:nth-child(2){grid-column:1}.c:nth-child(3){grid-column:2}.c:nth-child(4){grid-column:3}.c:nth-child(5){grid-column:4}.c:nth-child(6){grid-column:5}
            .hex{grid-row:1;grid-column:2/5;z-index:1;position:relative}
            .hexs{position:absolute;inset:0;width:100%;height:100%}
            .hexs polygon{fill:var(--hex);stroke:var(--cl);stroke-width:1.6;vector-effect:non-scaling-stroke}
            .k{border-radius:10px;padding:8px 11px;font-size:12px;line-height:1.35;background:var(--b);border:1.5px solid var(--c);cursor:pointer;transition:opacity .15s,transform .15s,box-shadow .15s}
            .k:hover{box-shadow:0 4px 14px rgba(0,0,0,.12)}
            .k.fade{opacity:.22}
            .k.active{box-shadow:0 0 0 3px var(--lkb),0 0 0 5px var(--lk)}
            .k.match{box-shadow:0 0 0 3px var(--ptb),0 0 0 5px var(--pt)}
            .k b{display:block;font:600 12px/1.3 ui-monospace,"SF Mono",Menlo,Consolas,monospace;overflow-wrap:anywhere}
            .k i{display:block;font-style:normal;color:var(--mut)}
            .k u{display:block;text-decoration:none;font:11.5px/1.4 ui-monospace,"SF Mono",Menlo,Consolas,monospace;margin-top:2px;overflow-wrap:anywhere}
            .diagram.compact .k .det{display:none}
            .diagram.compact .k.open .det{display:block}
            .core-summary{display:none;text-align:center}
            .diagram.compact .mod:not(.core-open) .core-col .k:not(.core-summary){display:none}
            .diagram.compact .mod:not(.core-open) .core-col .core-summary{display:block}
            .ad{--c:var(--ad);--b:var(--adb)}
            .pt{--c:var(--pt);--b:var(--ptb)}
            .cl{--c:var(--cl);--b:var(--clb)}
            .lk{--c:var(--lk);--b:var(--lkb)}
            .dim{--c:var(--mut);--b:transparent;border-style:dashed;cursor:default}
            .in .pt{margin-left:-18px;box-shadow:0 2px 6px rgba(0,0,0,.06)}
            .out .pt{margin-right:-18px;box-shadow:0 2px 6px rgba(0,0,0,.06)}
            .acl{border-width:2.5px}
            .title{text-align:center;font-weight:700;font-size:14px;margin:0 0 2px}
            .title small{display:block;font-weight:400;font-size:12px;color:var(--mut)}
            .bridge{height:68px}
            .bridge>div{position:relative;grid-row:1;grid-column:2/5;display:flex;align-items:center;justify-content:center;z-index:3}
            .bridge span{background:var(--lkb);border:1.5px solid var(--lk);border-radius:999px;padding:4px 14px;font-size:12px;text-align:center}
            h2{font-size:18px;margin:28px 0 10px}
            .subhint{font-weight:400;font-size:13px;color:var(--mut)}
            .flow{list-style:none;margin:0 0 10px;padding:6px 10px;border-radius:12px;display:flex;flex-wrap:wrap;gap:6px 4px;align-items:center;cursor:pointer;border:1.5px solid transparent;transition:border-color .15s,background .15s}
            .flow:hover{background:rgba(106,76,192,.06);border-color:var(--lkb)}
            .flow.selected{background:rgba(106,76,192,.1);border-color:var(--lk)}
            .flow li{font:600 12px/1.3 ui-monospace,"SF Mono",Menlo,Consolas,monospace;padding:4px 9px;border-radius:999px;background:var(--b);border:1.5px solid var(--c)}
            .flow li:not(:last-child)::after{content:"\\25B8";margin-left:8px;color:var(--mut);font-weight:400}
            .notes{display:grid;grid-template-columns:repeat(auto-fit,minmax(260px,1fr));gap:12px 22px;margin-top:6px}
            .notes p{margin:0;color:var(--mut);font-size:14px}
            .notes b{color:var(--ink)}
            [hidden]{display:none!important}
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
            .scroll.cluster-mode{position:relative;width:100vw;margin-left:calc(50% - 50vw);height:78vh;min-height:560px;overflow:hidden;border-top:1.5px solid rgba(127,127,127,.22);border-bottom:1.5px solid rgba(127,127,127,.22);background-image:radial-gradient(rgba(127,127,127,.24) 1px,transparent 1px);background-size:22px 22px;cursor:grab}
            .scroll.cluster-mode.drag{cursor:grabbing}
            .canvas-toolbar{position:sticky;top:12px;left:16px;z-index:20;display:inline-flex;align-items:center;gap:6px;margin:12px 0 0 16px;padding:6px 10px;border-radius:999px;background:var(--bg);border:1.5px solid rgba(127,127,127,.35);box-shadow:0 4px 16px rgba(0,0,0,.1);font-size:12px}
            .canvas-toolbar button{font:inherit;font-weight:700;padding:3px 9px;border-radius:999px;border:1px solid rgba(127,127,127,.35);background:transparent;color:var(--ink);cursor:pointer}
            .canvas-toolbar small{color:var(--mut);margin-left:4px}
            .diagram.cluster{transform-origin:0 0;min-width:0;padding:0}
            .diagram.cluster>.heads,.diagram.cluster .bridge{display:none}
            .diagram.cluster .mod{position:absolute;display:flex;flex-direction:column;width:980px;background:var(--bg);border:1.5px solid rgba(127,127,127,.28);border-radius:16px;padding:12px 16px;box-shadow:0 10px 28px rgba(0,0,0,.09)}
            .diagram.cluster .mod .title{cursor:move}
            .diagram.cluster .mod>.mh{display:grid;margin-bottom:4px}
            .diagram.cluster .row{column-gap:54px}
            .diagram.cluster .k{padding:6px 9px;font-size:11.5px}
            .diagram.cluster .in .pt{margin-left:-12px}
            .diagram.cluster .out .pt{margin-right:-12px}
            .path-banner{display:flex;flex-wrap:wrap;align-items:center;gap:8px 12px;margin:0 0 14px;padding:9px 14px;border-radius:12px;background:var(--lkb);border:1.5px solid var(--lk);font-size:12.5px}
            .path-banner>span{font-weight:700;color:var(--lk)}
            .path-steps{display:flex;flex-wrap:wrap;gap:5px 4px;align-items:center}
            .path-steps span{font:600 11.5px/1.3 ui-monospace,"SF Mono",Menlo,Consolas,monospace;padding:3px 8px;border-radius:999px;background:var(--bg);border:1px solid var(--lk)}
            .path-steps span:not(:last-child)::after{content:"\\25B8";margin-left:7px;color:var(--lk)}
            #clearPath{margin-left:auto;font:inherit;font-size:12px;font-weight:600;padding:4px 10px;border-radius:999px;border:1.5px solid var(--lk);background:var(--bg);color:var(--ink);cursor:pointer}
            .chip-btn{font:inherit;font-size:12.5px;font-weight:600;padding:6px 13px;border-radius:999px;border:1.5px solid var(--lk);background:transparent;color:var(--ink);cursor:pointer;transition:background .15s,color .15s}
            .chip-btn[aria-pressed="true"],.chip-btn:hover{background:var(--lk);color:#fff}
            .k-head{display:flex;align-items:flex-start;justify-content:space-between;gap:6px}
            .info-btn{flex:0 0 auto;display:inline-flex;align-items:center;justify-content:center;width:20px;height:20px;padding:0;border-radius:999px;border:1px solid currentColor;background:transparent;color:var(--mut);font:700 11px/1 system-ui,sans-serif;cursor:pointer;opacity:.72;transition:opacity .15s,background .15s,color .15s,transform .15s}
            .info-btn:hover,.info-btn.active{opacity:1;background:var(--lk);border-color:var(--lk);color:#fff;transform:scale(1.08)}
            .hex-info{vertical-align:middle;margin-left:4px}
            .ov-info{position:relative;margin:4px auto 0}
            .inspector{position:fixed;top:16px;right:16px;bottom:16px;width:min(410px,calc(100vw - 32px));z-index:60;display:flex;flex-direction:column;background:var(--bg);color:var(--ink);border:1.5px solid rgba(127,127,127,.35);border-radius:16px;box-shadow:0 18px 48px rgba(0,0,0,.22);overflow:hidden}
            .insp-head{display:flex;align-items:flex-start;justify-content:space-between;gap:12px;padding:14px 16px;border-bottom:1px solid rgba(127,127,127,.22);background:rgba(127,127,127,.05)}
            .insp-badge{display:inline-block;font-size:11px;font-weight:700;text-transform:uppercase;letter-spacing:.04em;padding:2px 8px;border-radius:999px;background:var(--lkb);color:var(--lk);border:1px solid var(--lk);margin-bottom:4px}
            .insp-head h3{margin:0;font-size:17px;line-height:1.25;overflow-wrap:anywhere}
            .insp-close{flex:0 0 auto;width:28px;height:28px;border-radius:999px;border:1px solid rgba(127,127,127,.35);background:transparent;color:var(--ink);font-size:18px;line-height:1;cursor:pointer}
            .insp-close:hover{background:rgba(127,127,127,.15)}
            .insp-body{padding:14px 16px 20px;overflow-y:auto;display:flex;flex-direction:column;gap:14px;font-size:13.5px;line-height:1.48}
            .insp-sec{padding:10px 12px;border-radius:11px;border:1px solid rgba(127,127,127,.22);background:rgba(127,127,127,.04)}
            .insp-sec h4{margin:0 0 6px;font-size:11.5px;font-weight:700;text-transform:uppercase;letter-spacing:.05em;color:var(--mut)}
            .insp-sec p{margin:0}
            .insp-list{margin:6px 0 0;padding-left:16px}
            .insp-list li{margin:4px 0}
            .insp-chips{display:flex;flex-wrap:wrap;gap:6px;margin-top:6px}
            .insp-chip{font:600 11.5px/1.3 ui-monospace,"SF Mono",Menlo,Consolas,monospace;padding:4px 9px;border-radius:999px;border:1.5px solid var(--c,var(--lk));background:var(--b,var(--lkb));color:var(--ink);cursor:pointer}
            .insp-chip:hover{filter:brightness(.95)}
            .insp-methods{margin:6px 0 0;padding:0;list-style:none;display:flex;flex-direction:column;gap:4px}
            .insp-methods li{font:12px/1.35 ui-monospace,"SF Mono",Menlo,Consolas,monospace;padding:4px 7px;border-radius:6px;background:rgba(127,127,127,.09);overflow-wrap:anywhere}
            @media (max-width:720px){.inspector{top:auto;left:10px;right:10px;bottom:10px;width:auto;max-height:72vh}}
            """;

    private static final String JS_BODY = """
            var svg=document.getElementById("links"),box=svg.parentElement,NS="http://www.w3.org/2000/svg";
            var fCall=document.getElementById("fCall"),fImpl=document.getElementById("fImpl"),fCross=document.getElementById("fCross");
            function enabled(t){return (t=="call"&&fCall.checked)||(t=="impl"&&fImpl.checked)||(t=="cross"&&fCross.checked);}
            function R(id){var el=document.getElementById(id);if(!el)return null;var b=el.getBoundingClientRect();
            if(b.width===0&&b.height===0){var m=el.closest(".mod");var sum=m&&m.querySelector(".core-summary");if(!sum)return null;b=sum.getBoundingClientRect();if(b.width===0&&b.height===0)return null;}
            var o=box.getBoundingClientRect(),s=CL?zoom:1;
            return{l:(b.left-o.left)/s,r:(b.right-o.left)/s,t:(b.top-o.top)/s,b:(b.bottom-o.top)/s,cx:((b.left+b.right)/2-o.left)/s,cy:((b.top+b.bottom)/2-o.top)/s};}
            function add(d,cls,m,src,dst){var p=document.createElementNS(NS,"path");p.setAttribute("d",d);p.setAttribute("data-l","1");p.setAttribute("data-src",src);p.setAttribute("data-dst",dst);if(cls)p.setAttribute("class",cls);p.setAttribute("marker-end","url(#"+m+")");svg.appendChild(p);}
            var H=false,CL=false;
            function draw(){
            Array.prototype.slice.call(svg.querySelectorAll("path[data-l]")).forEach(function(p){svg.removeChild(p);});
            var out={},inn={};
            L.forEach(function(k){if(!enabled(k[2])||k[2]=="cross")return;var a=k[0]+"|"+(k[2]=="impl"?"l":"r"),b=k[1]+"|"+(k[2]=="impl"?"r":"l");out[a]=(out[a]||0)+1;inn[b]=(inn[b]||0)+1;});
            var oi={},ii={},crossIdx=0;
            L.forEach(function(k){
            if(!enabled(k[2]))return;
            var A=R(k[0]),B=R(k[1]);if(!A||!B)return;
            var t=k[2];
            if(t=="cross"){
              var off=(crossIdx++)*10;
              if(CL){
                var mA=document.getElementById(k[0]).closest(".mod"),mB=document.getElementById(k[1]).closest(".mod");
                var rA=mA?R(mA.id):A,rB=mB?R(mB.id):B;
                var sx=A.r+2,sy=A.cy;
                var tx=B.l-3,ty=B.cy;
                if(rA.r<rB.l){
                  var gx=(rA.r+rB.l)/2+off;
                  add("M"+sx+","+sy+" C"+(sx+45)+","+sy+" "+(gx-30)+","+sy+" "+gx+","+((sy+ty)/2)+" S"+(tx-45)+","+ty+" "+tx+","+ty,"cross","ch",k[0],k[1]);
                }else{
                  var exitX=Math.max(A.r,rA.r)+24+off;
                  var entryX=Math.min(B.l,rB.l)-26-off;
                  var laneY=(rA.b<rB.t)?(rA.b+rB.t)/2:(rA.t>rB.b?(rB.b+rA.t)/2:Math.min(rA.t,rB.t)-26-off);
                  add("M"+sx+","+sy+" H"+exitX+" V"+laneY+" H"+entryX+" V"+ty+" H"+tx,"cross","ch",k[0],k[1]);
                }
              }else if(!H){
                var mx=Math.max(A.r,B.r)+18+off;
                var midY=(A.cy+B.cy)/2;
                add("M"+(A.r+2)+","+A.cy+" H"+mx+" V"+midY+" H"+(B.l-24-off)+" V"+B.cy+" H"+(B.l-2),"cross","ch",k[0],k[1]);
              }else{
                var my=Math.max(A.b,B.b)+22+off;
                add("M"+A.cx+","+(A.b+2)+" V"+my+" H"+B.cx+" V"+(B.b+2),"cross","ch",k[0],k[1]);
              }
              return;
            }
            var side=t=="impl"?"l":"r",bs=t=="impl"?"r":"l";
            var ka=k[0]+"|"+side,kb=k[1]+"|"+bs;oi[ka]=(oi[ka]||0)+1;ii[kb]=(ii[kb]||0)+1;
            var ya=A.cy+(oi[ka]-(out[ka]+1)/2)*7,yb=B.cy+(ii[kb]-(inn[kb]+1)/2)*7;
            var x1=t=="impl"?(A.l-2):(A.r+2),x2=t=="impl"?(B.r+2):(B.l-2),dx=(x2-x1)*0.48;
            add("M"+x1+","+ya+" C"+(x1+dx)+","+ya+" "+(x2-dx)+","+yb+" "+x2+","+yb,t=="impl"?"impl":"",t=="impl"?"hh":"ah",k[0],k[1]);
            });
            if(activeIds)applyHighlight(activeIds);
            }
            var activeIds=null;
            function applyHighlight(ids){
              var allCards=document.querySelectorAll(".diagram .k[id]");
              var allPaths=svg.querySelectorAll("path[data-l]");
              if(!ids){
                allCards.forEach(function(c){c.classList.remove("fade","active");});
                allPaths.forEach(function(p){p.classList.remove("fade","glow");});
                return;
              }
              allCards.forEach(function(c){
                var hit=ids.indexOf(c.id)>=0;
                c.classList.toggle("fade",!hit);
                c.classList.toggle("active",hit);
              });
              allPaths.forEach(function(p){
                var hit=ids.indexOf(p.getAttribute("data-src"))>=0 && ids.indexOf(p.getAttribute("data-dst"))>=0;
                p.classList.toggle("fade",!hit);
                p.classList.toggle("glow",hit);
              });
            }
            var selectedCard=null,selectedFlow=null;
            var pathBanner=document.getElementById("pathBanner"),pathSteps=document.getElementById("pathSteps"),clearPathBtn=document.getElementById("clearPath");
            function traceFullPath(startId){
              var fwd={},bwd={};
              L.forEach(function(k){
                if(!enabled(k[2]))return;
                var src=k[0],dst=k[1];
                if(k[2]=="impl"){src=k[1];dst=k[0];}
                (fwd[src]=fwd[src]||[]).push(dst);
                (bwd[dst]=bwd[dst]||[]).push(src);
              });
              var up=[],seenUp={},q=[startId];seenUp[startId]=true;
              while(q.length){var c=q.shift();(bwd[c]||[]).forEach(function(p){if(!seenUp[p]){seenUp[p]=true;up.unshift(p);q.push(p);}});}
              var dn=[],seenDn={};seenDn[startId]=true;q=[startId];
              while(q.length){var c=q.shift();(fwd[c]||[]).forEach(function(n){if(!seenDn[n]){seenDn[n]=true;dn.push(n);q.push(n);}});}
              return up.concat([startId],dn);
            }
            function showPathBanner(ids){
              if(!ids||!ids.length){pathBanner.hidden=true;pathSteps.innerHTML="";return;}
              pathSteps.innerHTML="";
              ids.forEach(function(id){
                var el=document.getElementById(id);
                var sp=document.createElement("span");
                sp.textContent=el?el.getAttribute("data-name"):id;
                pathSteps.appendChild(sp);
              });
              pathBanner.hidden=false;
            }
            function clearSelection(){
              selectedCard=null;selectedFlow=null;activeIds=null;
              document.querySelectorAll(".flow").forEach(function(x){x.classList.remove("selected");});
              applyHighlight(null);showPathBanner(null);
              if(typeof closeInspector==="function")closeInspector();
            }
            clearPathBtn.onclick=clearSelection;
            document.addEventListener("keydown",function(e){if(e.key==="Escape")clearSelection();});
            document.querySelectorAll(".diagram .k[id]").forEach(function(card){
              card.addEventListener("mouseenter",function(){
                if(selectedFlow||selectedCard)return;
                var rel=[card.id];
                L.forEach(function(k){if(!enabled(k[2]))return;if(k[0]==card.id)rel.push(k[1]);if(k[1]==card.id)rel.push(k[0]);});
                activeIds=rel;applyHighlight(rel);
              });
              card.addEventListener("mouseleave",function(){
                if(selectedFlow||selectedCard)return;
                activeIds=null;applyHighlight(null);
              });
              card.addEventListener("click",function(e){
                e.stopPropagation();
                if(Dg.classList.contains("compact")){card.classList.toggle("open");draw();}
                if(selectedCard===card){clearSelection();return;}
                selectedFlow=null;
                document.querySelectorAll(".flow").forEach(function(x){x.classList.remove("selected");});
                selectedCard=card;
                var path=traceFullPath(card.id);
                activeIds=path;applyHighlight(path);showPathBanner(path);
                inspectNode(card.id);
              });
            });
            document.querySelectorAll(".flow").forEach(function(fl){
              fl.addEventListener("click",function(){
                if(selectedFlow===fl){clearSelection();return;}
                clearSelection();
                selectedFlow=fl;fl.classList.add("selected");
                var names=(fl.getAttribute("data-flow")||"").split(",");
                var ids=[];
                document.querySelectorAll(".diagram .k[data-name]").forEach(function(c){
                  if(names.indexOf(c.getAttribute("data-name"))>=0)ids.push(c.id);
                });
                activeIds=ids;applyHighlight(ids);showPathBanner(ids);
              });
            });
            [fCall,fImpl,fCross].forEach(function(cb){cb.addEventListener("change",draw);});
            var sb=document.getElementById("searchBox");
            sb.addEventListener("input",function(){
              var q=sb.value.trim().toLowerCase();
              document.querySelectorAll(".diagram .k[data-name]").forEach(function(c){
                c.classList.toggle("match",q.length>0 && c.getAttribute("data-name").toLowerCase().indexOf(q)>=0);
              });
            });
            var hd=document.querySelector(".diagram>.heads");
            document.querySelectorAll(".mod").forEach(function(m){var c=hd.cloneNode(true);c.classList.add("mh");m.insertBefore(c,m.firstChild);});
            draw();
            if(window.ResizeObserver)new ResizeObserver(draw).observe(box);
            window.addEventListener("resize",draw);window.addEventListener("load",draw);
            if(document.fonts&&document.fonts.ready)document.fonts.ready.then(draw);
            var D=document.getElementById("detail"),O=document.getElementById("overview"),bd=document.getElementById("vd"),bo=document.getElementById("vo"),dc=document.getElementById("detailControls");
            function show(d){D.hidden=!d;O.hidden=d;dc.hidden=!d;bd.setAttribute("aria-pressed",d);bo.setAttribute("aria-pressed",!d);if(d)draw();}
            bd.onclick=function(){show(true);};bo.onclick=function(){show(false);};
            var Dg=document.querySelector(".diagram"),SC=document.querySelector(".scroll"),lv=document.getElementById("lv"),lh=document.getElementById("lh"),lc=document.getElementById("lc");
            var cToolbar=document.getElementById("canvasToolbar"),zIn=document.getElementById("zIn"),zOut=document.getElementById("zOut"),zFit=document.getElementById("zFit"),zLbl=document.getElementById("zLbl");
            var panX=0,panY=0,zoom=1,worldW=1600,worldH=900;
            function applyTransform(){
              if(!CL){Dg.style.transform="";return;}
              Dg.style.transform="translate("+panX+"px,"+panY+"px) scale("+zoom+")";
              zLbl.textContent=Math.round(zoom*100)+"%";
              SC.style.backgroundPosition=panX+"px "+panY+"px";
            }
            function fitCluster(){
              if(!CL)return;
              var sw=SC.clientWidth||1200,sh=SC.clientHeight||640;
              zoom=Math.max(0.35,Math.min(1,Math.min((sw-40)/worldW,(sh-60)/worldH)));
              panX=Math.max(16,(sw-worldW*zoom)/2);
              panY=Math.max(16,(sh-worldH*zoom)/2);
              applyTransform();
            }
            function layoutCluster(){
              var mods=Array.prototype.slice.call(document.querySelectorAll(".diagram>.mod"));
              if(!mods.length)return;
              var modOf={};
              mods.forEach(function(m){m.querySelectorAll(".k[id]").forEach(function(k){modOf[k.id]=m.id;});});
              var adj={};mods.forEach(function(m){adj[m.id]={};});
              L.forEach(function(k){
                if(k[2]=="cross"){
                  var a=modOf[k[0]],b=modOf[k[1]];
                  if(a&&b&&a!==b){adj[a][b]=true;adj[b][a]=true;}
                }
              });
              var deg=function(id){return Object.keys(adj[id]).length;};
              var sorted=mods.slice().sort(function(a,b){return deg(b.id)-deg(a.id);});
              var hub=sorted[0],others=sorted.slice(1);
              var mw=980,gapX=110;
              var positions=[];
              if(others.length===0){
                positions.push({m:hub,x:40,y:20});
              }else if(others.length===1){
                positions.push({m:others[0],x:20,y:30});
                positions.push({m:hub,x:20+mw+gapX,y:30});
              }else{
                var cx=20+mw+gapX,cy=260;
                positions.push({m:hub,x:cx,y:cy});
                others.forEach(function(m,idx){
                  var linkedToHub=!!adj[hub.id][m.id];
                  if(idx%2===0){
                    positions.push({m:m,x:20,y:linkedToHub?Math.max(20,cy-180+Math.floor(idx/2)*320):20+idx*280});
                  }else{
                    positions.push({m:m,x:cx+mw+gapX,y:linkedToHub?Math.max(20,cy-180+Math.floor(idx/2)*320):20+idx*280});
                  }
                });
              }
              var maxX=0,maxY=0;
              positions.forEach(function(p){
                p.m.style.left=p.x+"px";p.m.style.top=p.y+"px";
                maxX=Math.max(maxX,p.x+mw+40);
                maxY=Math.max(maxY,p.y+p.m.offsetHeight+40);
              });
              worldW=maxX;worldH=maxY;
              Dg.style.width=worldW+"px";Dg.style.height=worldH+"px";
              fitCluster();
            }
            function lay(mode){
              H=(mode==="h");CL=(mode==="c");
              Dg.classList.toggle("h",H);
              Dg.classList.toggle("cluster",CL);
              SC.classList.toggle("cluster-mode",CL);
              cToolbar.hidden=!CL;
              if(!CL){
                Dg.style.width="";Dg.style.height="";Dg.style.transform="";SC.style.backgroundPosition="";
                document.querySelectorAll(".diagram>.mod").forEach(function(m){m.style.left="";m.style.top="";});
              }else{
                layoutCluster();
              }
              lv.setAttribute("aria-pressed",mode==="v");
              lh.setAttribute("aria-pressed",mode==="h");
              lc.setAttribute("aria-pressed",mode==="c");
              SC.scrollLeft=0;draw();
            }
            lv.onclick=function(){lay("v");};lh.onclick=function(){lay("h");};lc.onclick=function(){lay("c");};
            var bComp=document.getElementById("dc"),bDet=document.getElementById("dd");
            function setCompact(c){Dg.classList.toggle("compact",c);if(!c)document.querySelectorAll(".mod.core-open").forEach(function(m){m.classList.remove("core-open");});bComp.setAttribute("aria-pressed",c);bDet.setAttribute("aria-pressed",!c);draw();}
            bComp.onclick=function(){setCompact(true);};bDet.onclick=function(){setCompact(false);};
            document.querySelectorAll(".core-summary").forEach(function(cs){
              cs.addEventListener("click",function(e){
                if(e.target.closest(".info-btn"))return;
                var m=cs.closest(".mod");if(m){m.classList.add("core-open");draw();}
              });
            });
            zIn.onclick=function(){zoom=Math.min(2,zoom*1.15);applyTransform();};
            zOut.onclick=function(){zoom=Math.max(0.25,zoom/1.15);applyTransform();};
            zFit.onclick=fitCluster;
            SC.addEventListener("wheel",function(e){
              if(!CL)return;
              e.preventDefault();
              var rect=SC.getBoundingClientRect(),mx=e.clientX-rect.left,my=e.clientY-rect.top;
              var oldZ=zoom;
              zoom=e.deltaY<0?Math.min(2,zoom*1.1):Math.max(0.25,zoom/1.1);
              panX=mx-(mx-panX)*(zoom/oldZ);
              panY=my-(my-panY)*(zoom/oldZ);
              applyTransform();
            },{passive:false});
            var dragMod=null;
            document.querySelectorAll(".diagram>.mod .title").forEach(function(t){
              t.addEventListener("mousedown",function(e){
                if(!CL||e.button!==0)return;
                e.stopPropagation();
                var m=t.closest(".mod");
                dragMod={m:m,sx:e.clientX,sy:e.clientY,ox:parseFloat(m.style.left)||0,oy:parseFloat(m.style.top)||0};
              });
            });
            var dr=null;
            SC.addEventListener("mousedown",function(e){
              if(e.button!==0)return;
              if(CL&&e.target.closest("#canvasToolbar"))return;
              if(CL){dr={x:e.clientX,y:e.clientY,px:panX,py:panY,m:false};}
              else{dr={x:e.clientX,l:SC.scrollLeft,m:false};}
            });
            window.addEventListener("mousemove",function(e){
              if(dragMod){
                var dx=(e.clientX-dragMod.sx)/zoom,dy=(e.clientY-dragMod.sy)/zoom;
                dragMod.m.style.left=(dragMod.ox+dx)+"px";
                dragMod.m.style.top=(dragMod.oy+dy)+"px";
                draw();
                return;
              }
              if(!dr)return;
              var dx=e.clientX-dr.x,dy=(e.clientY-(dr.y||e.clientY));
              if(!dr.m&&(Math.abs(dx)>3||Math.abs(dy)>3)){dr.m=true;SC.classList.add("drag");}
              if(dr.m){
                if(CL){panX=dr.px+dx;panY=dr.py+dy;applyTransform();}
                else{SC.scrollLeft=dr.l-dx;}
                e.preventDefault();
              }
            });
            window.addEventListener("mouseup",function(){dragMod=null;dr=null;SC.classList.remove("drag");});
            var nodeIndex={},hexIndex={};
            (HD.hexagons||[]).forEach(function(hx){
              hexIndex[hx.name]=hx;
              [["driving","Driving Adapter"],["inbound","Inbound Port"],["core","Hexagon Core"],["outbound","Outbound Port"],["driven","Driven Adapter"]].forEach(function(pair){
                (hx[pair[0]]||[]).forEach(function(nd){nodeIndex[nd.id]={node:nd,hex:hx,col:pair[0],colLabel:pair[1]};});
              });
            });
            var inspPanel=document.getElementById("inspectorPanel"),inspBadge=document.getElementById("inspBadge"),inspTitle=document.getElementById("inspTitle"),inspBody=document.getElementById("inspBody"),inspClose=document.getElementById("inspClose"),inspectBtn=document.getElementById("inspectBtn");
            function escHtml(s){return String(s||"").replace(/&/g,"&amp;").replace(/</g,"&lt;").replace(/>/g,"&gt;").replace(/"/g,"&quot;");}
            function linksFrom(id,kind){return L.filter(function(k){return k[0]===id&&(!kind||k[2]===kind);}).map(function(k){return k[1];});}
            function linksTo(id,kind){return L.filter(function(k){return k[1]===id&&(!kind||k[2]===kind);}).map(function(k){return k[0];});}
            function chipFor(id){
              var info=nodeIndex[id];if(!info)return "";
              var cls=info.node.css||"lk";
              return '<button type="button" class="insp-chip '+escHtml(cls)+'" data-jump-node="'+escHtml(id)+'">'+escHtml(info.node.name)+' <small>('+escHtml(info.hex.title)+')</small></button>';
            }
            function hexChipFor(hexName){
              var hx=hexIndex[hexName];if(!hx)return "";
              return '<button type="button" class="insp-chip cl" data-jump-hex="'+escHtml(hexName)+'">'+escHtml(hx.title)+' hexagon</button>';
            }
            function sec(title,html){return '<div class="insp-sec"><h4>'+escHtml(title)+'</h4>'+html+'</div>';}
            function renderCustomText(val,fallbackHtml){
              if(val&&val.trim())return "<p>"+escHtml(val).replace(/\\n/g,"<br>")+"</p>";
              return fallbackHtml;
            }
            function inspectHexagon(hexName){
              var hx=hexIndex[hexName];if(!hx)return;
              var d=hx.desc||{};
              var autoRole=hx.roleLabel==="provider"?"Provider hexagon — exposes inbound ports consumed by other hexagons."
                :hx.roleLabel==="consumer"?"Consumer hexagon — orchestrates its own domain and requests capabilities from other hexagons via ACL/REST."
                :hx.roleLabel==="service"?"Independent microservice hexagon — owns its own domain, ports, and adapters."
                :"Standalone hexagon — self-contained domain module.";
              var roleHtml=d.role?'<p><b>'+escHtml(d.role)+'</b></p><p style="margin-top:4px;color:var(--mut);font-size:12px">'+escHtml(autoRole)+'</p>':"<p>"+escHtml(autoRole)+"</p>";
              var whatHtml=renderCustomText(d.description,'<p style="color:var(--mut);font-style:italic">No description provided yet.</p>');
              var offersHtml=d.offers?'<p style="margin-bottom:8px">'+escHtml(d.offers).replace(/\\n/g,"<br>")+'</p>':"";
              if(hx.inbound.length){
                offersHtml+='<div class="insp-chips">'+hx.inbound.map(function(n){return chipFor(n.id);}).join("")+'</div>';
                var mItems=[];
                hx.inbound.forEach(function(n){(n.methods||[]).forEach(function(m){mItems.push("<li><b>"+escHtml(n.name)+":</b> "+escHtml(m)+"</li>");});});
                if(mItems.length)offersHtml+='<ul class="insp-methods">'+mItems.join("")+'</ul>';
              }else if(!d.offers){offersHtml+="<p>No inbound ports declared.</p>";}
              var endpoints=[];
              hx.driving.forEach(function(drv){if(drv.subtitle)endpoints.push(drv.name+": "+drv.subtitle.replace(/\\n/g,", "));});
              if(endpoints.length)offersHtml+='<p style="margin-top:8px"><b>Entry points:</b> '+escHtml(endpoints.join(" | "))+'</p>';
              var callersOfHex={};
              hx.inbound.forEach(function(p){linksTo(p.id,"cross").forEach(function(srcId){var si=nodeIndex[srcId];if(si)callersOfHex[si.hex.name]=true;});});
              hx.driving.forEach(function(drv){linksTo(drv.id,"cross").forEach(function(srcId){var si=nodeIndex[srcId];if(si)callersOfHex[si.hex.name]=true;});});
              var callerKeys=Object.keys(callersOfHex);
              if(callerKeys.length)offersHtml+='<p style="margin-top:8px"><b>Consumed by:</b></p><div class="insp-chips">'+callerKeys.map(hexChipFor).join("")+'</div>';
              var reqHtml=d.requests?'<p style="margin-bottom:8px">'+escHtml(d.requests).replace(/\\n/g,"<br>")+'</p>':"";
              if(hx.outbound.length){
                reqHtml+='<div class="insp-chips">'+hx.outbound.map(function(n){return chipFor(n.id);}).join("")+'</div>';
                var rItems=[];
                hx.outbound.forEach(function(n){(n.methods||[]).forEach(function(m){rItems.push("<li><b>"+escHtml(n.name)+":</b> "+escHtml(m)+"</li>");});});
                if(rItems.length)reqHtml+='<ul class="insp-methods">'+rItems.join("")+'</ul>';
              }else if(!d.requests){reqHtml+="<p>No outbound ports required.</p>";}
              var targetHexes={};
              hx.driven.forEach(function(drv){linksFrom(drv.id,"cross").forEach(function(dstId){var di=nodeIndex[dstId];if(di)targetHexes[di.hex.name]=true;});});
              var targetKeys=Object.keys(targetHexes);
              if(targetKeys.length)reqHtml+='<p style="margin-top:8px"><b>Requests from other hexagons:</b></p><div class="insp-chips">'+targetKeys.map(hexChipFor).join("")+'</div>';
              openInspector("Hexagon",hx.title+" hexagon",sec("Role",roleHtml)+sec("What it does",whatHtml)+sec("What it offers",offersHtml)+sec("What it requests",reqHtml));
            }
            function inspectNode(id){
              var info=nodeIndex[id];if(!info)return;
              var n=info.node,hx=info.hex,col=info.col,d=n.desc||{};
              var isAcl=n.css.indexOf("acl")>=0,isDim=n.css.indexOf("dim")>=0;
              var badge=isAcl?"ACL Adapter":isDim?"Placeholder":info.colLabel;
              var autoRole="",offersHtml="",reqHtml="";
              if(col==="driving"){
                autoRole="Driving Adapter (Inbound / Primary) in "+hx.title+" hexagon.";
                offersHtml=n.subtitle?"<p>"+escHtml(n.subtitle).replace(/\\n/g,"<br>")+"</p>":"<p>External entry point / trigger for "+escHtml(hx.title)+" hexagon.</p>";
                var calls=linksFrom(id,"call");
                reqHtml=calls.length?'<p>Calls inbound/outbound port(s):</p><div class="insp-chips">'+calls.map(chipFor).join("")+'</div>':"<p>No outgoing port calls detected.</p>";
              }else if(col==="inbound"){
                autoRole="Inbound Port (Driving Port / Use-Case Interface) of "+hx.title+" hexagon.";
                offersHtml=(n.methods&&n.methods.length)?'<ul class="insp-methods">'+n.methods.map(function(m){return "<li>"+escHtml(m)+"</li>";}).join("")+'</ul>':"<p>Use-case interface boundary.</p>";
                var callers=linksTo(id,"call").concat(linksTo(id,"cross"));
                if(callers.length)offersHtml+='<p style="margin-top:8px"><b>Called by:</b></p><div class="insp-chips">'+callers.map(chipFor).join("")+'</div>';
                var impls=linksTo(id,"impl");
                reqHtml=impls.length?'<p>Fulfilled (implemented) by core:</p><div class="insp-chips">'+impls.map(chipFor).join("")+'</div>':"<p>Implemented by the hexagon core.</p>";
              }else if(col==="core"){
                autoRole="Hexagon Core (Domain / Application Service) in "+hx.title+" hexagon.";
                var implPorts=linksFrom(id,"impl");
                offersHtml=implPorts.length?'<p>Implements inbound port(s):</p><div class="insp-chips">'+implPorts.map(chipFor).join("")+'</div>':"<p>Internal domain logic &amp; rules.</p>";
                var outCalls=linksFrom(id,"call");
                reqHtml=outCalls.length?'<p>Requests via outbound port(s):</p><div class="insp-chips">'+outCalls.map(chipFor).join("")+'</div>':"<p>No outbound port dependencies detected.</p>";
              }else if(col==="outbound"){
                autoRole="Outbound Port (Driven Port / SPI Interface) of "+hx.title+" hexagon.";
                var coreCallers=linksTo(id,"call");
                offersHtml=(n.methods&&n.methods.length)?'<ul class="insp-methods">'+n.methods.map(function(m){return "<li>"+escHtml(m)+"</li>";}).join("")+'</ul>':"<p>Outbound SPI contract.</p>";
                if(coreCallers.length)offersHtml+='<p style="margin-top:8px"><b>Used by:</b></p><div class="insp-chips">'+coreCallers.map(chipFor).join("")+'</div>';
                var providers=linksTo(id,"impl");
                reqHtml=providers.length?'<p>Implemented by driven adapter(s):</p><div class="insp-chips">'+providers.map(chipFor).join("")+'</div>':"<p>Awaiting driven adapter implementation.</p>";
              }else{
                if(isAcl){
                  autoRole="ACL Adapter (Anti-Corruption Layer) in "+hx.title+" hexagon.";
                }else if(isDim){
                  autoRole="Placeholder / Unwired Adapter in "+hx.title+" hexagon.";
                }else{
                  autoRole="Driven Adapter (Outbound / Secondary) in "+hx.title+" hexagon.";
                }
                var implOut=linksFrom(id,"impl");
                offersHtml=implOut.length?'<p>Implements outbound port(s):</p><div class="insp-chips">'+implOut.map(chipFor).join("")+'</div>':"<p>Not implementing a port yet.</p>";
                var crossOut=linksFrom(id,"cross");
                if(crossOut.length){
                  reqHtml='<p>Calls across hexagon boundary:</p><div class="insp-chips">'+crossOut.map(chipFor).join("")+'</div>';
                }else if(n.subtitle){
                  reqHtml="<p>"+escHtml(n.subtitle).replace(/\\n/g,"<br>")+"</p>";
                }else{
                  reqHtml="<p>External system / infrastructure I/O.</p>";
                }
              }
              var roleHtml=d.role?'<p><b>'+escHtml(d.role)+'</b></p><p style="margin-top:4px;color:var(--mut);font-size:12px">'+escHtml(autoRole)+'</p>':"<p>"+escHtml(autoRole)+"</p>";
              var whatHtml=renderCustomText(d.description,'<p style="color:var(--mut);font-style:italic">No description provided yet.</p>');
              if(d.offers)offersHtml='<p style="margin-bottom:8px">'+escHtml(d.offers).replace(/\\n/g,"<br>")+'</p>'+offersHtml;
              if(d.requests)reqHtml='<p style="margin-bottom:8px">'+escHtml(d.requests).replace(/\\n/g,"<br>")+'</p>'+reqHtml;
              openInspector(badge,n.name,sec("Role",roleHtml)+sec("What it does",whatHtml)+sec("What it offers",offersHtml)+sec("What it requests",reqHtml));
            }
            function openInspector(badge,title,bodyHtml){
              inspBadge.textContent=badge;
              inspTitle.textContent=title;
              inspBody.innerHTML=bodyHtml;
              inspPanel.hidden=false;
              inspectBtn.setAttribute("aria-pressed","true");
            }
            function closeInspector(){
              inspPanel.hidden=true;
              inspectBtn.setAttribute("aria-pressed","false");
            }
            inspClose.onclick=closeInspector;
            inspectBtn.onclick=function(){
              if(!inspPanel.hidden){closeInspector();return;}
              if(selectedCard){inspectNode(selectedCard.id);}
              else if(HD.hexagons&&HD.hexagons.length){inspectHexagon(HD.hexagons[0].name);}
            };
            document.addEventListener("keydown",function(e){if(e.key==="Escape"&&!inspPanel.hidden)closeInspector();});
            document.querySelectorAll(".hex-info").forEach(function(btn){
              btn.addEventListener("mousedown",function(e){e.stopPropagation();});
              btn.addEventListener("click",function(e){e.stopPropagation();inspectHexagon(btn.getAttribute("data-hex"));});
            });
            document.querySelectorAll(".card-info").forEach(function(btn){
              btn.addEventListener("mousedown",function(e){e.stopPropagation();});
              btn.addEventListener("click",function(e){
                e.stopPropagation();
                var id=btn.getAttribute("data-node-id");
                var card=document.getElementById(id);
                if(card){
                  selectedFlow=null;
                  document.querySelectorAll(".flow").forEach(function(x){x.classList.remove("selected");});
                  selectedCard=card;
                  var path=traceFullPath(id);
                  activeIds=path;applyHighlight(path);showPathBanner(path);
                }
                inspectNode(id);
              });
            });
            inspBody.addEventListener("click",function(e){
              var jn=e.target.closest("[data-jump-node]");
              if(jn){
                var id=jn.getAttribute("data-jump-node");
                var card=document.getElementById(id);
                if(card){
                  selectedCard=card;
                  var path=traceFullPath(id);
                  activeIds=path;applyHighlight(path);showPathBanner(path);
                  card.scrollIntoView({behavior:"smooth",block:"nearest",inline:"nearest"});
                }
                inspectNode(id);
                return;
              }
              var jh=e.target.closest("[data-jump-hex]");
              if(jh){inspectHexagon(jh.getAttribute("data-jump-hex"));}
            });
            """;
}
