"""Split assets-src/lab_games/components.glb into one small GLB per part (see docs/lab_games/PLAN.md)."""
import struct,json,io,copy,itertools,os,sys
try:
    from PIL import Image
except ImportError:
    Image=None  # textures are then copied at full size
SRC='assets-src/lab_games/components.glb'
DEST='app/src/main/assets/lab_games/parts'
if not os.path.exists(SRC): sys.exit('Upload the model first: '+SRC)
b=open(SRC,'rb').read()
L=struct.unpack('<I',b[12:16])[0];J=json.loads(b[20:20+L]);BIN=b[28+L:]
I=[1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1]
def mul(a,c): return [sum(a[k*4+r]*c[col*4+k] for k in range(4)) for col in range(4) for r in range(4)]
def local(n):
    if 'matrix' in n: return n['matrix']
    x,y,z,w=n.get('rotation',[0,0,0,1]);s=n.get('scale',[1,1,1]);t=n.get('translation',[0,0,0])
    R=[1-2*(y*y+z*z),2*(x*y+z*w),2*(x*z-y*w),2*(x*y-z*w),1-2*(x*x+z*z),2*(y*z+x*w),2*(x*z+y*w),2*(y*z-x*w),1-2*(x*x+y*y)]
    return [R[0]*s[0],R[1]*s[0],R[2]*s[0],0,R[3]*s[1],R[4]*s[1],R[5]*s[1],0,R[6]*s[2],R[7]*s[2],R[8]*s[2],0,*t,1]
def split(top,parent,name):
    out={'asset':dict(J['asset']),'scene':0,'nodes':[],'meshes':[],'accessors':[],'bufferViews':[],'materials':[],'textures':[],'images':[],'samplers':J.get('samplers',[])}
    data=bytearray();memo={};lo=[1e18]*3;hi=[-1e18]*3
    def raw(v):
        v=J['bufferViews'][v];o=v.get('byteOffset',0);return BIN[o:o+v['byteLength']]
    def addview(d,extra):
        while len(data)%4: data.append(0)
        out['bufferViews'].append({'buffer':0,'byteOffset':len(data),'byteLength':len(d),**extra});data.extend(d);return len(out['bufferViews'])-1
    def once(key,lst,make):
        if key not in memo:
            item=make();out[lst].append(item);memo[key]=len(out[lst])-1
        return memo[key]
    def acc(i):
        def make():
            a=dict(J['accessors'][i]);v=J['bufferViews'][a['bufferView']]
            size={5120:1,5121:1,5122:2,5123:2,5125:4,5126:4}[a['componentType']]*{'SCALAR':1,'VEC2':2,'VEC3':3,'VEC4':4}[a['type']]
            stride=v.get('byteStride',size);o=v.get('byteOffset',0)+a.pop('byteOffset',0)
            d=b''.join(BIN[o+k*stride:o+k*stride+size]+bytes(-size%4) for k in range(a['count']))
            extra={'target':v['target']} if 'target' in v else {}
            if size%4 and v.get('target')==34963:d=BIN[o:o+a['count']*size]
            elif size%4:extra['byteStride']=size+(-size%4)
            a['bufferView']=addview(d,extra);return a
        return once(('a',i),'accessors',make)
    def image(i):
        def make():
            if Image is None:return {'mimeType':J['images'][i]['mimeType'],'bufferView':addview(raw(J['images'][i]['bufferView']),{})}
            im=Image.open(io.BytesIO(raw(J['images'][i]['bufferView'])));im.thumbnail((256,256));f=io.BytesIO()
            png=J['images'][i]['mimeType']=='image/png'
            im.save(f,'PNG' if png else 'JPEG',**({'optimize':True} if png else {'quality':85}))
            return {'mimeType':J['images'][i]['mimeType'],'bufferView':addview(f.getvalue(),{})}
        return once(('i',i),'images',make)
    def texture(i):
        def make():
            t=dict(J['textures'][i]);t['source']=image(t['source']);return t
        return once(('t',i),'textures',make)
    def fix(o):
        if isinstance(o,dict):
            for k,v in o.items():
                if k.endswith('Texture'): v['index']=texture(v['index'])
                else: fix(v)
    def material(i):
        def make():
            m=copy.deepcopy(J['materials'][i]);fix(m);return m
        return once(('m',i),'materials',make)
    def node(i,world):
        n=dict(J['nodes'][i]);W=mul(world,local(n))
        if 'mesh' in n:
            m=copy.deepcopy(J['meshes'][n['mesh']])
            for p in m['primitives']:
                a=J['accessors'][p['attributes']['POSITION']]
                for c in itertools.product(*zip(a['min'],a['max'])):
                    for r in range(3):
                        v=W[r]*c[0]+W[4+r]*c[1]+W[8+r]*c[2]+W[12+r];lo[r]=min(lo[r],v);hi[r]=max(hi[r],v)
                p['attributes']={k:acc(v) for k,v in p['attributes'].items()}
                if 'indices' in p:p['indices']=acc(p['indices'])
                if 'material' in p:p['material']=material(p['material'])
            out['meshes'].append(m);n['mesh']=len(out['meshes'])-1
        kids=[node(c,W) for c in n.pop('children',[])]
        if kids:n['children']=kids
        out['nodes'].append(n);return len(out['nodes'])-1
    child=node(top,parent)
    out['nodes'].append({'name':name+'_frame','matrix':parent,'children':[child]});f=len(out['nodes'])-1
    out['nodes'].append({'name':name,'translation':[-(lo[0]+hi[0])/2,-lo[1],-(lo[2]+hi[2])/2],'children':[f]})
    out['scenes']=[{'nodes':[len(out['nodes'])-1]}]
    for k in('textures','images','materials'):
        if not out[k]:del out[k]
    while len(data)%4:data.append(0)
    out['buffers']=[{'byteLength':len(data)}]
    js=json.dumps(out,separators=(',',':')).encode();js+=b' '*(-len(js)%4)
    g=struct.pack('<III',0x46546C67,2,28+len(js)+len(data))+struct.pack('<II',len(js),0x4E4F534A)+js+struct.pack('<II',len(data),0x004E4942)+bytes(data)
    return g,[hi[r]-lo[r] for r in range(3)]
W=I;i=J['scenes'][0]['nodes'][0]
while J['nodes'][i].get('name')!='GLTF_SceneRootNode':
    W=mul(W,local(J['nodes'][i]));i=J['nodes'][i]['children'][0]
W=mul(W,local(J['nodes'][i]))
names='led capacitor_electrolytic resistor_axial_blue diode_switching to92 to220 capacitor_film capacitor_ceramic resistor_axial push_button inductor_radial breadboard'.split()
kids=J['nodes'][i]['children'];assert len(kids)==len(names),[J['nodes'][k]['name'] for k in kids]
os.makedirs(DEST,exist_ok=True)
for k,n in zip(kids,names):
    g,size=split(k,W,n);open(DEST+'/'+n+'.glb','wb').write(g);print(n,len(g)//1024,'KB')
open(DEST+'/CREDITS.txt','w').write('"[CC0] Set of Electronic Components" by literallylara (Sketchfab), licensed CC Attribution.\nModified: split into separate parts, recentred, textures resized.\n')
