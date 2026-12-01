package local.dev.mavenproject7process;

import local.dev.mavenproject7process.ProcessModel.*;
import java.nio.charset.Charset;
import java.util.*;
import java.io.ByteArrayOutputStream;

/** Deterministic, arrow-free PDF generation from descriptive process knowledge. */
public final class PdfGenerator {
    /** Returns PDF 1.4 bytes. Each call owns its pages, layout and navigation state. */
    public byte[] generate(ProcessModel model) {
        var rendering = new Rendering();
        rendering.scope(Objects.requireNonNull(model).process(), null);
        return rendering.pdf();
    }

    private static final class Rendering {
        final int W=1190,H=842;
        final int ROW_HEIGHT=80, CARD_HEIGHT=70, ROWS_PER_PAGE=8;
        final List<StringBuilder> pages=new ArrayList<>();
        private record Dest(int page, int x, int y) { }
        private record Link(int page, int x, int y, int w, int h, String target) { }
        final Map<String,Dest> destinations=new LinkedHashMap<>();
        final List<Link> links=new ArrayList<>();
        StringBuilder p;
        int y;
        void dest(String key,int x,int y) {
            destinations.put(key,new Dest(pages.size()-1,x,y));
        }
        void link(int x,int y,int w,int h,String target) {
            links.add(new Link(pages.size()-1,x,y,w,h,target));
        }
        void nav(int x,int y,String label,String target) {
            text(x,y,9,label);
            link(x,y-10,(int)Math.ceil(Math.min(width(display(label),9,false),W-x-35)),13,target);
        }
        String id(BaseElement e) {
            return e.id();
        }
        String name(BaseElement e) {
            return e.name().isBlank()?e.id():e.name();
        }
        String kind(BaseElement e) {
            return switch(e) {
                case SubProcess n -> "subProcess";
                case Task n -> "task";
                case Event n -> n.type()==EventType.START?"startEvent":"endEvent";
                case Gateway n -> n.type()==GatewayType.EXCLUSIVE?"exclusiveGateway":"parallelGateway";
                default -> "other";
            };
        }
        String label(BaseElement e) {
            return switch(kind(e)) {
                case "subProcess" -> "Subprocess";
                case "task" -> "Task";
                case "startEvent" -> "Start";
                case "endEvent" -> "End";
                case "exclusiveGateway" -> "Decision";
                case "parallelGateway" -> "Parallel gateway";
                default -> "Element";
            };
        }
        // Standard Helvetica advances in 1/1000 em; conservative bounds for WinAnsi extensions.
        private final int[] HELVETICA = {
                278,278,355,556,556,889,667,191,333,333,389,584,278,333,278,278,
                556,556,556,556,556,556,556,556,556,556,278,278,584,584,584,556,
                1015,667,667,722,722,667,611,778,722,278,500,667,556,833,722,778,
                667,778,722,667,611,722,667,944,667,667,611,278,278,278,469,556,
                333,556,556,500,556,556,278,556,556,222,222,500,222,833,556,556,
                556,556,333,500,278,556,500,722,500,500,500,334,260,334,584
            };


        /** Resolve fallback notation before measuring or wrapping; keep surrogate pairs intact. */
        String display(String value) {
            var result = new StringBuilder();
            var encoder = Charset.forName("windows-1252").newEncoder();
            for (int cp : value.codePoints().toArray()) {
                String character = new String(Character.toChars(cp));
                if (encoder.canEncode(character)) result.append(character);
                else result.append(String.format(Locale.ROOT, "[U+%04X]", cp));
            }
            return result.toString();
        }

        String esc(String value) {
            return display(value).replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
        }
        double width(String displayed, int size, boolean mono) {
            return mono ? displayed.length() * size * 0.6 : displayed.chars().map(c -> c >= 32 && c <= 126 ? HELVETICA[c - 32] : 1100) .sum() * size / 1000.0;
        }
        void text(int x, int y, int size, String value) {
            String shown = display(value);
            double measured = width(shown, size, false);
            double scale = measured == 0 ? 100 : Math.min(100, 100 * (W - x - 35) / measured);
            p.append("0.10 0.20 0.30 rg BT /F1 " + size + " Tf " + scale + " Tz " + x + " " + (H-y) + " Td (" + esc(shown) + ") Tj ET\n");
        }
        void rect(int x,int y,int w,int h) {
            p.append("0.94 0.96 0.98 rg 0.65 0.72 0.78 RG "+x+" "+(H-y-h)+" "+w+" "+h+" re B\n");
        }
        void page(String title,String subtitle) {
            p=new StringBuilder();
            pages.add(p);
            text(35,35,11,"PROCESS UNDERSTANDING / GUIDED PDF / ENGINEERING ALPHA");
            text(35,70,23,title);
            text(35,94,11,subtitle);
            text(35,820,10,"Descriptive knowledge | Page "+pages.size());
            y=125;
        }
        List<String> wrap(String value, int size, double available, boolean mono) {
            var result = new ArrayList<String>();
            for (String line : display(value).split("\\R", -1)) {
                while (width(line, size, mono) > available) {
                    double used = 0;
                    int end = 0, space = -1;
                    while (end < line.length()) {
                        int tokenEnd = end + 1;
                        if (line.startsWith("[U+", end)) {
                            int close = line.indexOf(']', end);
                            if (close >= 0 && close - end <= 9 && line.substring(end, close + 1).matches("\\[U\\+[0-9A-F]{4,6}\\]")) tokenEnd = close + 1;
                        }
                        double next = width(line.substring(end, tokenEnd), size, mono);
                        if (used + next > available && end > 0) break;
                        used += next;
                        if (line.charAt(end) == ' ' && end > 0) space = end;
                        end = tokenEnd;
                    }
                    if (space > 0) end = space;
                    result.add(line.substring(0, end));
                    line = line.substring(end);
                }
                result.add(line);
            }
            return result;
        }
        void line(String value) {
            for (String row : wrap(value, 11, W - 80, false)) {
                if (y > 780) page("Knowledge reference", "Continued");
                text(40, y, 11, row);
                y += 15;
            }
        }
        void docLine(String value) {
            for (String row : wrap(value, 11, W - 80, true)) {
                if (y > 780) page("Knowledge reference", "Continued");
                p.append("0.10 0.20 0.30 rg BT /F2 11 Tf 100 Tz 40 " + (H-y) + " Td (" + esc(row) + ") Tj ET\n");
                y += 15;
            }
        }
        List<String> qs(BaseElement e) {
            return e.openQuestions();
        }
        void questionPanel(BaseElement e,List<FlowNode> ns,List<SequenceFlow> fs,int[] rank,int[] row,int stage,int band) {
            int yy=150;
            text(935,135,12,"OPEN QUESTIONS");
            var owners=new ArrayList<BaseElement>();
            if(stage==0&&band==0)owners.add(e);
            for(int i=0;i<ns.size();i++)if(rank[i]/4==stage/4&&row[i]/ROWS_PER_PAGE==band)owners.add(ns.get(i));
            for(SequenceFlow f:fs) {
                for(int i=0;i<ns.size();i++)if(id(ns.get(i)).equals(f.source().id())&&rank[i]/4==stage/4&&row[i]/ROWS_PER_PAGE==band)owners.add(f);
            }
            for(BaseElement owner:owners) {
                var q=qs(owner);
                for(int j=0;j<q.size();j++) {
                    if(yy>710) {
                        nav(935,yy,"More questions...","questions:"+id(e));
                        return;
                    }
                    String key="question:"+id(owner)+":"+j;
                    nav(935,yy,"Q / "+id(owner).substring(0,Math.min(24,id(owner).length())),key);
                    yy+=14;
                    int k=0;
                    for(String t:wrap(q.get(j),10,220,false)) {
                        if(k++==4||yy>735) {
                            nav(935,yy,"Read full question",key);
                            yy+=14;
                            break;
                        }
                        text(935,yy,10,t);
                        yy+=13;
                    }
                    yy+=10;
                }
            }
        }
        void identity(BaseElement e) {
            line("Element: "+e.id()+" | "+kind(e)+" | Name: "+e.name());
            if(e instanceof Gateway g)line("Gateway direction: "+g.direction().xmlName);
        }
        void laneRegister(FlowElementsContainer c) {
            for(LaneSet set:c.laneSets()) {
                line("Lane set: "+set.id());
                for(Lane l:set.lanes()) {
                    line("Lane: "+l.id()+" | "+l.name());
                    for(FlowNode n:l.flowNodeRefs())line("Lane member: "+n.id());
                }
            }
        }
        void notes(BaseElement e) {
            identity(e);
            for(String d:e.documentation()) {
                line("Documentation: "+name(e));
                for(String t:d.split("\\R",-1))docLine(t);
                y+=8;
            }
            for(String q:e.openQuestions()) {
                line("OPEN QUESTION | "+name(e)+": "+q);
            }
        }
        void collection(BaseElement e,String parent,List<FlowNode> ns) {
            for(int start=0;start<ns.size();start+=12) {
                page(name(e),"Collection / independent members / no sequence flows");
                if(start==0)dest("scope:"+id(e),35,70);
                if(parent!=null)nav(900,94,"Return to parent activity",parent);
                nav(900,110,"Knowledge reference","register:"+id(e));
                for(int i=start;i<Math.min(start+12,ns.size());i++) {
                    FlowNode n=ns.get(i);
                    int x=40+((i-start)%3)*370, yy=145+((i-start)/3)*155;
                    rect(x,yy,350,135);
                    dest("node:"+id(n),x,yy);
                    text(x+12,yy+20,10,(i+1)+" / "+label(n));
                    int z=yy+40;
                    for(String t:wrap(name(n),12,326,false)) {
                        if(z>yy+90)break;
                        text(x+12,z,12,t);
                        z+=15;
                    }
                    if(n instanceof SubProcess sp)nav(x+12,yy+112,sp.isDefined()?"Open subprocess":"Undefined subprocess / details","scope:"+id(n));
                    else nav(x+12,yy+112,"Knowledge reference","register:"+id(e));
                    if(!qs(n).isEmpty())nav(x+220,yy+112,"Questions: "+qs(n).size(),"question:"+id(n)+":0");
                }
            }
            var owners=new ArrayList<BaseElement>();
            owners.add(e);
            owners.addAll(ns);
            if(owners.stream().anyMatch(o->!qs(o).isEmpty())) {
                page(name(e),"Open question register");
                dest("questions:"+id(e),35,70);
                for(BaseElement owner:owners)for(int j=0;j<qs(owner).size();j++) {
                    if(y>740)page(name(e),"Open questions continued");
                    dest("question:"+id(owner)+":"+j,40,y);
                    nav(40,y,"Return to "+name(owner),owner==e?"scope:"+id(e):"node:"+id(owner));
                    y+=17;
                    line(qs(owner).get(j));
                    y+=12;
                }
            }
            page(name(e),"Collection knowledge reference");
            dest("register:"+id(e),35,70);
            nav(900,94,"Return to collection","scope:"+id(e));
            notes(e);
            laneRegister((FlowElementsContainer)e);
            for(FlowNode n:ns) {
                line("Member: "+name(n)+" ["+id(n)+"]");
                if(!(n instanceof SubProcess))notes(n);
            }
            for(FlowNode n:ns)if(n instanceof SubProcess)scope(n,"node:"+id(n));
        }
        void scope(BaseElement e,String parent) {
            var container=(FlowElementsContainer)e;
            var ns=container.flowNodes();
            var fs=container.sequenceFlows();
            if(fs.isEmpty()&&!ns.isEmpty()) {
                collection(e,parent,ns);
                return;
            }
            var lanes=new ArrayList<String>();
            var lm=new HashMap<String,Integer>();
            for(Lane l:container.lanes()) {
                int k=lanes.size();
                lanes.add(name(l));
                for(FlowNode ref:l.flowNodeRefs())lm.put(ref.id(),k);
            }
            lanes.add("Unassigned");
            var idx=new HashMap<String,Integer>();
            for(int i=0;i<ns.size();i++)idx.put(id(ns.get(i)),i);
            // Iterative depth-first traversal removes only edges to active ancestors from ranking.
            int count=ns.size();
            int[] rank=new int[count], indeg=new int[count], color=new int[count], cursor=new int[count];
            var adj=new ArrayList<List<Integer>>();
            var dag=new ArrayList<List<Integer>>();
            for(int i=0;i<count;i++) {
                adj.add(new ArrayList<>());
                dag.add(new ArrayList<>());
            }
            for(SequenceFlow f:fs)adj.get(idx.get(f.source().id())).add(idx.get(f.target().id()));
            var roots=new ArrayList<Integer>();
            for(int i=0;i<count;i++)if(kind(ns.get(i)).equals("startEvent"))roots.add(i);
            for(int i=0;i<count;i++)if(!roots.contains(i))roots.add(i);
            for(int root:roots) {
                if(color[root]!=0)continue;
                var stack=new ArrayDeque<Integer>();
                stack.push(root);
                color[root]=1;
                while(!stack.isEmpty()) {
                    int u=stack.peek();
                    if(cursor[u]==adj.get(u).size()) {
                        color[u]=2;
                        stack.pop();
                        continue;
                    }
                    int v=adj.get(u).get(cursor[u]++);
                    if(color[v]==1)continue;
                    dag.get(u).add(v);
                    indeg[v]++;
                    if(color[v]==0) {
                        color[v]=1;
                        stack.push(v);
                    }
                }
            }
            var ready=new PriorityQueue<Integer>();
            for(int i=0;i<count;i++)if(indeg[i]==0)ready.add(i);
            int visited=0;
            while(!ready.isEmpty()) {
                int u=ready.remove();
                visited++;
                for(int v:dag.get(u)) {
                    rank[v]=Math.max(rank[v],rank[u]+1);
                    if(--indeg[v]==0)ready.add(v);
                }
            }
            if(visited!=count)throw new IllegalStateException("Ranking graph contains a cycle");
            if(fs.isEmpty())for(int i=0;i<count;i++)rank[i]=i;
            var slots=new HashMap<String,Integer>();
            int[] row=new int[count], heights=new int[lanes.size()];
            for(int i=0;i<count;i++) {
                int l=lm.getOrDefault(id(ns.get(i)),lanes.size()-1);
                row[i]=slots.merge(l+":"+rank[i],1,Integer::sum)-1;
                heights[l]=Math.max(heights[l],row[i]+1);
            }
            int[] offsets=new int[lanes.size()];
            int total=0;
            for(int l=0;l<lanes.size();l++) {
                offsets[l]=total;
                total+=heights[l];
            }
            for(int i=0;i<count;i++)row[i]+=offsets[lm.getOrDefault(id(ns.get(i)),lanes.size()-1)];
            int max=Arrays.stream(rank).max().orElse(0);
            int bands=Math.max(1,(total+ROWS_PER_PAGE-1)/ROWS_PER_PAGE);
            for(int stage=0;stage<=max;stage+=4)for(int band=0;band<bands;band++) {
                page(name(e),count==0?"Undefined subprocess":fs.isEmpty()?"Collection / no sequence flows":"Stages "+(stage+1)+"-"+Math.min(stage+4,max+1)+" | lane band "+(band+1)+"/"+bands);
                if(stage==0&&band==0)dest("scope:"+id(e),35,70);
                if(parent!=null)nav(900,94,"Return to parent activity",parent);
                nav(900,110,"Transition register","register:"+id(e));
                int rh=ROW_HEIGHT;
                for(int l=0;l<lanes.size();l++) {
                    int lo=Math.max(offsets[l],band*ROWS_PER_PAGE),hi=Math.min(offsets[l]+heights[l],band*ROWS_PER_PAGE+ROWS_PER_PAGE);
                    if(lo>=hi)continue;
                    int yy=125+(lo-band*ROWS_PER_PAGE)*rh;
                    rect(35,yy,145,(hi-lo)*rh);
                    int z=yy+17;
                    for(String t:wrap(lanes.get(l),10,131,false)) {
                        text(42,z,10,t);
                        z+=12;
                    }
                    rect(180,yy,735,(hi-lo)*rh);
                }
                for(int i=0;i<count;i++) {
                    if(rank[i]/4!=stage/4||row[i]/ROWS_PER_PAGE!=band)continue;
                    FlowNode n=ns.get(i);
                    int x=190+(rank[i]%4)*182,yy=130+(row[i]%ROWS_PER_PAGE)*rh;
                    rect(x,yy,172,CARD_HEIGHT);
                    dest("node:"+id(n),x,yy);
                    if(!qs(n).isEmpty())nav(x+115,yy+13,"Q"+qs(n).size(),"question:"+id(n)+":0");
                    if(kind(n).equals("subProcess"))nav(x+5,yy+44,"Open subprocess","scope:"+id(n));
                    text(x+5,yy+13,9,(i+1)+" / "+label(n));
                    int z=yy+26;
                    for(String t:wrap(name(n),10,162,false)) {
                        if(z>yy+(n instanceof SubProcess?34:46))break;
                        text(x+5,z,10,t);
                        z+=12;
                    }
                    var next=new ArrayList<String>();
                    var prev=new ArrayList<String>();
                    for(SequenceFlow f:fs) {
                        int u=idx.get(f.source().id()),v=idx.get(f.target().id());
                        if(u==i)next.add(""+(v+1));
                        if(v==i)prev.add(""+(u+1));
                    }
                    int px=x+35;
                    text(x+5,yy+55,8,"FROM");
                    for(String v:prev) {
                        if(px>x+135) {
                            nav(px,yy+55,"...","register:"+id(e));
                            break;
                        }
                        nav(px,yy+55,v,"node:"+id(ns.get(Integer.parseInt(v)-1)));
                        px+=v.length()*6+5;
                    }
                    px=x+35;
                    text(x+5,yy+66,8,"NEXT");
                    for(String v:next) {
                        if(px>x+135) {
                            nav(px,yy+66,"...","register:"+id(e));
                            break;
                        }
                        nav(px,yy+66,v,"node:"+id(ns.get(Integer.parseInt(v)-1)));
                        px+=v.length()*6+5;
                    }
                }
                questionPanel(e,ns,fs,rank,row,stage,band);
            }
            var owners=new ArrayList<BaseElement>();
            owners.add(e);
            owners.addAll(ns);
            owners.addAll(fs);
            if(owners.stream().anyMatch(o->!qs(o).isEmpty())) {
                page(name(e),"Open question register");
                dest("questions:"+id(e),35,70);
                for(BaseElement owner:owners) {
                    var q=qs(owner);
                    for(int j=0;j<q.size();j++) {
                        if(y>740)page(name(e),"Open questions continued");
                        dest("question:"+id(owner)+":"+j,40,y);
                        String target=owner==e?"scope:"+id(e):ns.contains(owner)?"node:"+id(owner):"register:"+id(e);
                        nav(40,y,"Return to "+name(owner),target);
                        y+=17;
                        line(q.get(j));
                        y+=12;
                    }
                }
            }
            page(name(e),"Transition register and knowledge reference");
            dest("register:"+id(e),35,70);
            nav(900,94,"Return to diagram","scope:"+id(e));
            for(SequenceFlow f:fs) {
                if(y>760)page(name(e),"Transition register continued");
                nav(40,y,"From "+(idx.get(f.source().id())+1),"node:"+f.source().id());
                nav(120,y,"To "+(idx.get(f.target().id())+1),"node:"+f.target().id());
                y+=15;
                line(id(f)+" | "+f.name());
                line("Source: "+f.source().id()+" | Target: "+f.target().id());
                line(f.condition().map(c->"Condition: "+c).orElse("Condition: (absent)"));
                notes(f);
            }
            notes(e);
            laneRegister((FlowElementsContainer)e);
            for(FlowNode n:ns)if(!kind(n).equals("subProcess")) {
                line("Activity: "+name(n)+" ["+id(n)+"]");
                notes(n);
            }
            for(FlowNode n:ns)if(kind(n).equals("subProcess"))scope(n,"node:"+id(n));
        }
        byte[] bytes(String s) {
            return s.getBytes(Charset.forName("windows-1252"));
        }
        byte[] pdf() {
            var objs=new ArrayList<String>();
            objs.add("<< /Type /Catalog /Pages 2 0 R >>");
            String kids="";
            for(int i=0;i<pages.size();i++)kids+=(4+2*i)+" 0 R ";
            objs.add("<< /Type /Pages /Count "+pages.size()+" /Kids ["+kids+"] >>");
            objs.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>");
            for(int i=0;i<pages.size();i++) {
                String s=pages.get(i).toString();
                String ann="";
                for(Link l:links) {
                    if(l.page()!=i)continue;
                    Dest d=destinations.get(l.target());
                    if(d==null)throw new IllegalStateException("Missing destination "+l.target());
                    ann+="<< /Type /Annot /Subtype /Link /Rect ["+l.x()+" "+(H-l.y()-l.h())+" "+(l.x()+l.w())+" "+(H-l.y())+"] /Border [0 0 0] /Dest ["+(4+2*d.page())+" 0 R /XYZ "+d.x()+" "+(H-d.y())+" null] >> ";
                }
                objs.add("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 1190 842] /Resources << /Font << /F1 3 0 R /F2 "+(4+2*pages.size())+" 0 R >> >> /Annots ["+ann+"] /Contents "+(5+2*i)+" 0 R >>");
                objs.add("<< /Length "+bytes(s).length+" >>\nstream\n"+s+"endstream");
            }
            objs.add("<< /Type /Font /Subtype /Type1 /BaseFont /Courier /Encoding /WinAnsiEncoding >>");
            var b=new ByteArrayOutputStream();
            b.writeBytes(bytes("%PDF-1.4\n"));
            var offsets=new ArrayList<Integer>();
            for(int i=0;i<objs.size();i++) {
                offsets.add(b.size());
                b.writeBytes(bytes((i+1)+" 0 obj\n"+objs.get(i)+"\nendobj\n"));
            }
            int x=b.size();
            b.writeBytes(bytes("xref\n0 "+(objs.size()+1)+"\n0000000000 65535 f \n"));
            for(int o:offsets)b.writeBytes(bytes(String.format(Locale.ROOT,"%010d 00000 n \n",o)));
            b.writeBytes(bytes("trailer\n<< /Size "+(objs.size()+1)+" /Root 1 0 R >>\nstartxref\n"+x+"\n%%EOF\n"));
            return b.toByteArray();
        }
    }
}
