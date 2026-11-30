package local.dev.mavenproject7process;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.io.ByteArrayOutputStream;
import local.dev.mavenproject7process.ProcessModel.*;
/**
 * Model-only PDF 1.4 generation. Layout/writer migrated from processviewer RC10,
 * commit b601c82f69ebb6935b2236740db34301a8876296; see UNIFICATION-REPORT.md.
 */
public final class PdfGenerator {
    /** Generates deterministic bytes. Each call has independent rendering state. */
    public byte[] generate(ProcessModel model) {
        var renderer = new Rendering();
        renderer.renderScope(Objects.requireNonNull(model).process());
        return renderer.pdfBytes();
    }

    private static final class Rendering {
        final List<String> pages=new ArrayList<>();
        StringBuilder content;
        int pageWidth=842,pageHeight=595;
        final List<String> sizes=new ArrayList<>();
        void savePage() {
            pages.add(content.toString());
            sizes.add(pageWidth+" "+pageHeight);
        }

        static String id(BaseElement e) { return e.id(); }
        static String name(BaseElement e) { return e.name().isEmpty() ? e.id() : e.name(); }
        void appendCommand(String s) {
            content.append(s).append('\n');
        }
        static String encodePdfText(String s) {
            var b=new StringBuilder();
            for(byte v:s.getBytes(java.nio.charset.Charset.forName("windows-1252")))b.append(String.format(Locale.ROOT,"%02X",v&255));
            return b.toString();
        }
        // Standard Helvetica ASCII advances in 1/1000 em; WinAnsi extensions use
        // a conservative bound. No installed fonts, AWT or display server required.
        private static final int[] HELVETICA = {
            278,278,355,556,556,889,667,191,333,333,389,584,278,333,278,278,
            556,556,556,556,556,556,556,556,556,556,278,278,584,584,584,556,
            1015,667,667,722,722,667,611,778,722,278,500,667,556,833,722,778,
            667,778,722,667,611,722,667,944,667,667,611,278,278,278,469,556,
            333,556,556,500,556,556,278,556,556,222,222,500,222,833,556,556,
            556,556,333,500,278,556,500,722,500,500,500,334,260,334,584
        };
        void text(double x, double y, int size, String value) {
            textFit(x, y, size, value, pageWidth - x - 30, false);
        }
        void textFit(double x, double y, int size, String value, double width, boolean mono) {
            var charset = java.nio.charset.Charset.forName("windows-1252");
            if (!charset.newEncoder().canEncode(value))
                throw new IllegalArgumentException("Unsupported PDF character in: " + value);
            double measured = mono ? value.length() * size * 0.6
                    : value.chars().map(c -> c >= 32 && c <= 126 ? HELVETICA[c-32] : 1100).sum() * size / 1000.0;
            double scale = measured == 0 ? 100 : Math.min(100, 100 * width / measured);
            appendCommand("0.12 0.18 0.25 rg BT /" + (mono ? "F2" : "F1") + " " + size
                    + " Tf " + scale + " Tz " + x + " " + y + " Td <" + encodePdfText(value) + "> Tj ET");
        }
        void line(double x,double y,double X,double Y) {
            appendCommand(x+" "+y+" m "+X+" "+Y+" l S");
        }
        void rect(double x,double y,double w,double h) {
            appendCommand("0.93 0.96 0.99 rg 0.25 0.40 0.60 RG "+x+" "+y+" "+w+" "+h+" re B");
        }
        int wrap(double x,double y,String s,int max,int size,double width) {
            int count = 0;
            String row="";
            for(String w:s.split(" ")) {
                if(!row.isEmpty()&&row.length()+w.length()+1>max) {
                    textFit(x,y,size,row,width,false);
                    count++;
                    y-=size+3;
                    row="";
                }
                row+=(row.isEmpty()?"":" ")+w;
            }
            if(!row.isEmpty()) { textFit(x,y,size,row,width,false); count++; }
            return count;
        }

        // Diagram orchestration and graph layout
        void renderScope(FlowElementsContainer scope) {
            var nodes = scope.flowNodes();
            var edges = scope.sequenceFlows();
            var e = (BaseElement) scope;

            var idx = new LinkedHashMap<String,Integer>();
            for (int i = 0; i < nodes.size(); i++) idx.put(id(nodes.get(i)), i);
            pageWidth=842;
            pageHeight=Math.max(300,180+((nodes.size()+2)/3)*105);
            content=new StringBuilder();
            text(36,pageHeight-35,11,"PROCESS DIAGRAM / CONTAINMENT");
            text(36,pageHeight-65,22,name(e));
            text(36,pageHeight-87,10,id(e)+"  |  "+nodes.size()+" nodes / "+edges.size()+" sequence flows");
            if(edges.isEmpty()) {
                int i=0;
                for(var n:nodes) {
                    int x=36+(i%3)*260,y=pageHeight-175-(i/3)*105;
                    rect(x,y,246,78);
                    text(x+10,y+60,9,id(n));
                    wrap(x+10,y+40,name(n),34,13,226);
                    i++;
                }
                text(36,45,10,nodes.isEmpty() && scope instanceof SubProcess
                        ? "Undefined subprocess. No internal flow nodes recorded."
                        : "Containment only. No sequence flows in this scope.");
            }
            else {
                int n=nodes.size();
                int[] rank=new int[n], indeg=new int[n];
                var adj=new ArrayList<List<Integer>>();
                for(int i=0; i<n; i++)adj.add(new ArrayList<>());
                for(var f:edges) {
                    int u=idx.get(f.source().id()),v=idx.get(f.target().id());
                    adj.get(u).add(v);
                    indeg[v]++;
                }
                var q=new PriorityQueue<Integer>();
                for(int i=0; i<n; i++)if(indeg[i]==0)q.add(i);
                int done=0;
                while(!q.isEmpty()) {
                    int u=q.remove();
                    done++;
                    for(int v:adj.get(u)) {
                        rank[v]=Math.max(rank[v],rank[u]+1);
                        if(--indeg[v]==0)q.add(v);
                    }
                }
                if(done!=n) {
                    Arrays.fill(rank,0);
                    for(int i=0; i<n; i++)for(int v:adj.get(i))if(v>i)rank[v]=Math.max(rank[v],rank[i]+1);
                }
                int levels=Arrays.stream(rank).max().orElse(0)+1;
                int[] counts=new int[levels];
                for(int r:rank)counts[r]++;
                int max=Arrays.stream(counts).max().orElse(1);
                int dx=240,dy=140,bw=180,bh=60;
                pageWidth=Math.max(842,max*dx+160);
                pageHeight=Math.max(300,levels*dy+150);
                content=new StringBuilder();
                text(36,pageHeight-35,11,"PROCESS DIAGRAM / GRID ROUTING");
                text(36,pageHeight-65,22,name(e));
                text(36,pageHeight-87,10,id(e)+" | "+n+" nodes / "+edges.size()+" flows");
                int[] xs=new int[n],ys=new int[n],used=new int[levels];
                for(int i=0; i<n; i++) {
                    int r=rank[i];
                    xs[i]=((pageWidth/2+(2*used[r]++-counts[r]+1)*dx/2)/10)*10;
                    ys[i]=pageHeight-130-r*dy;
                    ys[i]=ys[i]/10*10;
                }
                // Stable barycentric ordering within each layer, using predecessor positions.
                for(int r=1; r<levels; r++) {
                    var layer=new ArrayList<Integer>();
                    for(int i=0; i<n; i++)if(rank[i]==r)layer.add(i);
                    layer.sort(Comparator.<Integer>comparingDouble(v-> {
                        double sum=0;
                        int c=0;
                        for(int u=0; u<n; u++)if(adj.get(u).contains(v)) {
                            sum+=xs[u];
                            c++;
                        }
                        return c==0?xs[v]:sum/c;
                    }).thenComparingInt(v->v));
                    for(int j=0; j<layer.size(); j++)xs[layer.get(j)]=((pageWidth/2+(2*j-layer.size()+1)*dx/2)/10)*10;
                }
                int gw=pageWidth/10+1,gh=pageHeight/10+1;
                boolean[][] blocked=new boolean[gw][gh];
                int[][] occupied=new int[gw][gh];
                for(int i=0; i<n; i++)for(int x=(xs[i]-bw/2)/10; x<=(xs[i]+bw/2)/10; x++)for(int y=(ys[i]-bh/2)/10; y<=(ys[i]+bh/2)/10; y++)blocked[x][y]=true;
                var outgoing=new ArrayList<List<SequenceFlow>>();
                var incoming=new ArrayList<List<SequenceFlow>>();
                for(int i=0; i<n; i++) {
                    outgoing.add(new ArrayList<>());
                    incoming.add(new ArrayList<>());
                }
                for(var f:edges) {
                    outgoing.get(idx.get(f.source().id())).add(f);
                    incoming.get(idx.get(f.target().id())).add(f);
                }
                for(int i=0; i<n; i++) {
                    outgoing.get(i).sort(Comparator.comparingInt(f->xs[idx.get(f.target().id())]));
                    incoming.get(i).sort(Comparator.comparingInt(f->xs[idx.get(f.source().id())]));
                }
                for(var f:edges) {
                    int u=idx.get(f.source().id()),v=idx.get(f.target().id());
                    int sx=port(xs[u],outgoing.get(u),f),tx=port(xs[v],incoming.get(v),f);
                    int sy=boundary(nodes.get(u),xs[u],ys[u],sx,false),ty=boundary(nodes.get(v),xs[v],ys[v],tx,true);
                    int x=sx/10,y=(ys[u]-bh/2)/10-1,X=tx/10,Y=(ys[v]+bh/2)/10+1;
                    var path=routeConnector(blocked,occupied,x,y,X,Y);
                    appendCommand("0.20 0.30 0.42 RG 1.5 w");
                    line(sx,sy,x*10,y*10);
                    for(int j=1; j<path.size(); j++) {
                        int A=path.get(j-1),B=path.get(j);
                        line(A/gh*10,A%gh*10,B/gh*10,B%gh*10);
                    }
                    line(X*10,Y*10,tx,ty);
                    appendCommand("0.20 0.30 0.42 rg "+tx+" "+ty+" m "+(tx-5)+" "+(ty+9)+" l "+(tx+5)+" "+(ty+9)+" l h f");
                }
                for(int i=0; i<n; i++)drawNode(nodes.get(i),xs[i],ys[i]);
                text(36,35,10,"Explicit sequence flows only. See flow register for labels.");
            }
            renderRegisters(scope,nodes,edges);
            savePage();
            for (var node : nodes) if (node instanceof SubProcess sub) renderScope(sub);
        }

        // Authored notes and structural registers
        static List<RegisterLine> collectNotes(FlowElementsContainer scope, List<FlowNode> nodes,
                                         List<SequenceFlow> edges, boolean questionsOnly) {
            var owners = new ArrayList<BaseElement>();
            owners.add((BaseElement) scope);
            owners.addAll(nodes);
            owners.addAll(edges);
            var lines = new ArrayList<RegisterLine>();
            for (var owner : owners) {
                var local = new ArrayList<>(questionsOnly ? owner.openQuestions() : owner.documentation());
                if (!questionsOnly && owner instanceof Gateway gateway)
                    local.add((gateway.type() == GatewayType.PARALLEL ? "Parallel gateway" : "Exclusive gateway")
                            + ". Gateway direction: " + gateway.direction().xmlName);
                if (local.isEmpty()) continue;
                heading(lines, name(owner));
                rows(lines, id(owner));
                int count = 0;
                for (String raw : local) {
                    if (count++ > 0) rows(lines, "");
                    rows(lines, raw);
                }
                rows(lines, "");
            }
            if (lines.isEmpty()) rows(lines, "None recorded in input.");
            return lines;
        }
        static List<RegisterLine> laneRegister(FlowElementsContainer scope) {
            var lines = new ArrayList<RegisterLine>();
            for (var lane : scope.lanes()) {
                heading(lines, "Lane: " + name(lane));
                rows(lines, id(lane));
                for (var node : lane.flowNodeRefs()) rows(lines, "Member: " + node.id());
                rows(lines, "");
            }
            if (lines.isEmpty()) rows(lines, "No lanes in this scope.");
            return lines;
        }
        static List<RegisterLine> flowRegister(List<SequenceFlow> edges) {
            var lines = new ArrayList<RegisterLine>();
            int k = 1;
            for (var flow : edges) {
                heading(lines, (k++) + ". " + flow.id());
                rows(lines, "From: " + flow.source().id());
                rows(lines, "To: " + flow.target().id());
                if (!flow.name().isEmpty()) rows(lines, "Name: " + flow.name());
                flow.condition().ifPresent(condition -> rows(lines, "Condition: " + condition));
                rows(lines, "");
            }
            if (lines.isEmpty()) rows(lines, "No sequence flows in this scope.");
            return lines;
        }

        // Two-column register pagination
        void renderRegisters(FlowElementsContainer scope,List<FlowNode> nodes,List<SequenceFlow> edges) {
            int diagramW=pageWidth, diagramH=pageHeight, gap=24, col=570, margin=30;
            int pageW=Math.max(diagramW,2*margin+2*col+gap);
            var sections=List.of(collectNotes(scope,nodes,edges,true),collectNotes(scope,nodes,edges,false),laneRegister(scope),flowRegister(edges));
            String[] titles= {
                "Open questions","Documentation","Lane register","Flow register"
            };
            String[] colors= {
                "0.98 0.91 0.78","0.88 0.93 0.98","0.88 0.95 0.90","0.89 0.92 0.94"
            };
            record Panel(int section,int start,int count,int column,int layer,int offset) {
            }
            var panels=new ArrayList<Panel>();
            int total=sections.stream().mapToInt(List::size).sum();
            int capacity=Math.min(64,Math.max(12,(total+1)/2+9));
            int column=0,layer=0,used=0;
            for(int i=0; i<sections.size(); i++) {
                int offset=0;
                while(offset<sections.get(i).size()) {
                    if(capacity-used<5) {
                        used=0;
                        if(++column==2) {
                            column=0;
                            layer++;
                        }
                    }
                    int count=Math.min(capacity-used-3,sections.get(i).size()-offset);
                    panels.add(new Panel(i,offset,count,column,layer,used));
                    offset+=count;
                    used+=count+3;
                }
            }
            int layerHeight=capacity*18+52, textHeight=layer*layerHeight+used*18;
            for(var panel:panels)textHeight=Math.max(textHeight,panel.layer()*layerHeight+(panel.offset()+panel.count()+3)*18);
            int shift=textHeight+40;
            String old=content.toString();
            content=new StringBuilder();
            appendCommand("q 1 0 0 1 "+((pageW-diagramW)/2)+" "+shift+" cm");
            appendCommand(old);
            appendCommand("Q");
            pageWidth=pageW;
            pageHeight=diagramH+shift;
            // A vertical rule separates columns; a full-width band marks each new layer.
            for(int l=0; l<=layer; l++) {
                int top=shift-10-l*layerHeight;
                int bottom=top;
                for(var panel:panels)if(panel.layer()==l)bottom=Math.min(bottom,top-(panel.offset()+panel.count()+3)*18);
                appendCommand("0.78 0.82 0.86 RG 0.7 w");
                line(margin+col+gap/2,top,margin+col+gap/2,bottom);
                if(l>0) {
                    appendCommand("0.89 0.92 0.94 rg "+margin+" "+(top+8)+" "+(2*col+gap)+" 28 re f");
                    text(margin+10,top+17,14,"Continuation - Layer "+(l+1));
                }
            }
            for(var panel:panels) {
                int i=panel.section(),y=shift-10-panel.layer()*layerHeight-panel.offset()*18,xx=margin+panel.column()*(col+gap);
                appendCommand(colors[i]+" rg "+xx+" "+(y-25)+" "+col+" 25 re f");
                text(xx+8,y-17,16,titles[i]+(panel.start()==0?"":" (continued)"));
                for(int j=0; j<panel.count(); j++) {
                    var row = sections.get(i).get(panel.start()+j);
                    int fontSize = row.heading() ? 14 : row.monospace() ? 11 : 12;
                    textFit(xx+4, y-43-j*18, fontSize, row.text(), col-8, row.monospace());
                }
            }
        }

        private record RegisterLine(String text, boolean heading, boolean monospace) { }
        private static void heading(List<RegisterLine> lines, String text) {
            addRows(lines, text, true);
        }
        private static void rows(List<RegisterLine> lines, String text) {
            addRows(lines, text, false);
        }
        private static void addRows(List<RegisterLine> lines, String text, boolean heading) {
            for (String line : text.split("\\R", -1)) {
                boolean mono = !heading && line.matches(".*\\S {2,}\\S.*");
                while (line.length() > 76) {
                    int k = line.lastIndexOf(' ', 76);
                    if (k < 15) k = 76;
                    lines.add(new RegisterLine(line.substring(0,k), heading, mono));
                    line = line.substring(k).stripLeading();
                }
                lines.add(new RegisterLine(line, heading, mono));
            }
        }

        // Node geometry and connector routing
        static int port(int center,List<SequenceFlow> edges,SequenceFlow f) {
            int count=edges.size();
            return center+(count<=1?0:10*Math.max(-8,Math.min(8,2*edges.indexOf(f)-count+1)));
        }
        static boolean gateway(FlowNode e) {
            return e instanceof Gateway;
        }
        static boolean event(FlowNode e) {
            return e instanceof Event;
        }
        static int boundary(FlowNode e,int cx,int cy,int x,boolean top) {
            int h=30;
            if(gateway(e))h=30-Math.abs(x-cx)/3;
            else if(event(e))h=20;
            return cy+(top?h:-h);
        }
        void drawNode(FlowNode e,int x,int y) {
            if(gateway(e)) {
                appendCommand("0.99 0.95 0.83 rg 0.55 0.42 0.20 RG 1 w "+x+" "+(y+30)+" m "+(x+90)+" "+y+" l "+x+" "+(y-30)+" l "+(x-90)+" "+y+" l h B");
                wrap(x-62,y+9,name(e),34,8,124);
                text(x-2,y+20,7,((Gateway)e).type() == GatewayType.PARALLEL ? "+" : "X");
                text(x-40,y-15,7,id(e));
            }
            else if(event(e)) {
                appendCommand("0.93 0.96 0.99 rg 0.25 0.40 0.60 RG "+(((Event)e).type() == EventType.END?"2.5":"1")+" w");
                double r=20,k=11.046;
                appendCommand((x+r)+" "+y+" m "+(x+r)+" "+(y+k)+" "+(x+k)+" "+(y+r)+" "+x+" "+(y+r)+" c "+(x-k)+" "+(y+r)+" "+(x-r)+" "+(y+k)+" "+(x-r)+" "+y+" c "+(x-r)+" "+(y-k)+" "+(x-k)+" "+(y-r)+" "+x+" "+(y-r)+" c "+(x+k)+" "+(y-r)+" "+(x+r)+" "+(y-k)+" "+(x+r)+" "+y+" c B");
                int rows = wrap(x+25,y+8,name(e),15,9,120);
                textFit(x+25,y+8-rows*12-7,7,id(e),120,false);
            }
            else {
                rect(x-90,y-30,180,60);
                wrap(x-82,y+13,name(e),26,11,164);
                textFit(x-82,y-25,8,id(e),e instanceof SubProcess ? 140 : 164,false);
                if (e instanceof SubProcess) text(x+65,y-25,10,"[+]");
            }
        }
        static List<Integer> routeConnector(boolean[][] b,int[][] used,int x,int y,int X,int Y) {
            int w=b.length,h=b[0].length,N=w*h,start=(x*h+y)*5+4,end=X*h+Y;
            int[] d=new int[N*5],prev=new int[N*5];
            Arrays.fill(d,Integer.MAX_VALUE);
            Arrays.fill(prev,-1);
            record Step(int id,int cost) {
            }
            var q=new PriorityQueue<Step>(Comparator.comparingInt(Step::cost).thenComparingInt(Step::id));
            d[start]=0;
            q.add(new Step(start,0));
            int[][] dirs= {
                {
                    0,-1
                }, {
                    -1,0
                }, {
                    1,0
                }, {
                    0,1
                }
            };
            int finish=-1;
            while(!q.isEmpty()) {
                var a=q.remove();
                if(a.cost()!=d[a.id()])continue;
                int cell=a.id()/5,old=a.id()%5;
                if(cell==end) {
                    finish=a.id();
                    break;
                }
                for(int z=0; z<4; z++) {
                    int i=cell/h+dirs[z][0],j=cell%h+dirs[z][1];
                    if(i<3||i>=w-3||j<6||j>=h-8||b[i][j])continue;
                    int v=(i*h+j)*5+z,c=a.cost()+1+12*used[i][j]+(old!=4&&old!=z?7:0);
                    if(c<d[v]) {
                        d[v]=c;
                        prev[v]=a.id();
                        q.add(new Step(v,c));
                    }
                }
            }
            if(finish<0)throw new IllegalStateException("No route");
            var path=new ArrayList<Integer>();
            for(int v=finish; v!=-1; v=prev[v]) {
                int cell=v/5;
                path.add(cell);
                used[cell/h][cell%h]++;
            }
            Collections.reverse(path);
            return path;
        }

        // PDF serialization
        static byte[] bytes(String s) {
            return s.getBytes(StandardCharsets.US_ASCII);
        }
        byte[] pdfBytes() {
            var out=new ByteArrayOutputStream();
            var offsets=new ArrayList<Integer>();
            out.writeBytes(bytes("%PDF-1.4\n"));
            var objs=new ArrayList<String>();
            objs.add("<< /Type /Catalog /Pages 2 0 R >>");
            String kids="";
            for(int i=0; i<pages.size(); i++)kids+=(4+i*2)+" 0 R ";
            objs.add("<< /Type /Pages /Count "+pages.size()+" /Kids ["+kids+"] >>");
            objs.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>");
            for(int i=0; i<pages.size(); i++) {
                String s=pages.get(i);
                objs.add("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 "+sizes.get(i)+"] /Resources << /Font << /F1 3 0 R /F2 "+(4+pages.size()*2)+" 0 R >> >> /Contents "+(5+i*2)+" 0 R >>");
                objs.add("<< /Length "+bytes(s).length+" >>\nstream\n"+s+"endstream");
            }
            objs.add("<< /Type /Font /Subtype /Type1 /BaseFont /Courier /Encoding /WinAnsiEncoding >>");
            for(int i=0; i<objs.size(); i++) {
                offsets.add(out.size());
                out.writeBytes(bytes((i+1)+" 0 obj\n"+objs.get(i)+"\nendobj\n"));
            }
            int pos=out.size();
            out.writeBytes(bytes("xref\n0 "+(objs.size()+1)+"\n0000000000 65535 f \n"));
            for(int o:offsets)out.writeBytes(bytes(String.format(Locale.ROOT,"%010d 00000 n \n",o)));
            out.writeBytes(bytes("trailer\n<< /Size "+(objs.size()+1)+" /Root 1 0 R >>\nstartxref\n"+pos+"\n%%EOF\n"));
            return out.toByteArray();
        }

    }
}
