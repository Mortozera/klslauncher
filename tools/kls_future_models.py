"""Generate original low-poly GLB components with glTF metallic-roughness materials."""
import json, struct, math
from pathlib import Path
out=Path("out/models")
out.mkdir(parents=True,exist_ok=True)
colors=["4CC9FF","E8BE65","FF453A","FF4FCE","426B99","B5D477","7BE8FF","FF9F0A","30D158","B7A7FF"]
names=["cyber-blue","black-gold-elite","carbon-racing-x","cyberpunk-future","white-titanium","jeep-tactical","space-infinity","solar-fusion","matrix-hud","quantum-glass"]
def export(path,n,inner,depth,color):
    vertices=[]; normals=[]
    def quad(a,b,c,d):
        u=[b[i]-a[i] for i in range(3)]; v=[c[i]-a[i] for i in range(3)]
        normal=[u[1]*v[2]-u[2]*v[1],u[2]*v[0]-u[0]*v[2],u[0]*v[1]-u[1]*v[0]]
        l=math.sqrt(sum(x*x for x in normal))
        for p in (a,b,c,a,c,d):
            vertices.extend(p); normals.extend(x/l for x in normal)
    def p(i,r,z):
        a=i*2*math.pi/n
        return (r*math.cos(a),r*math.sin(a),z)
    for i in range(n):
        j=i+1
        a,b,c,d=p(i,1,depth),p(j,1,depth),p(j,inner,depth),p(i,inner,depth)
        e,f,g,h=p(i,1,0),p(j,1,0),p(j,inner,0),p(i,inner,0)
        quad(a,b,c,d);quad(e,f,b,a);quad(h,d,c,g);quad(h,g,f,e)
    pos=struct.pack("<%sf"%len(vertices),*vertices)
    norm=struct.pack("<%sf"%len(normals),*normals)
    binary=pos+norm
    rgb=[int(color[i:i+2],16)/255 for i in (0,2,4)]
    doc={"asset":{"version":"2.0","generator":"KLS Future"},"scene":0,"scenes":[{"nodes":[0]}],"nodes":[{"mesh":0}],"meshes":[{"primitives":[{"attributes":{"POSITION":0,"NORMAL":1},"material":0}]}],"materials":[{"pbrMetallicRoughness":{"baseColorFactor":rgb+[1],"metallicFactor":0.85,"roughnessFactor":0.23},"doubleSided":True}],"buffers":[{"byteLength":len(binary)}],"bufferViews":[{"buffer":0,"byteOffset":0,"byteLength":len(pos),"target":34962},{"buffer":0,"byteOffset":len(pos),"byteLength":len(norm),"target":34962}],"accessors":[{"bufferView":0,"componentType":5126,"count":len(vertices)//3,"type":"VEC3","min":[min(vertices[i::3]) for i in range(3)],"max":[max(vertices[i::3]) for i in range(3)]},{"bufferView":1,"componentType":5126,"count":len(normals)//3,"type":"VEC3"}]}
    data=json.dumps(doc,separators=(",",":")).encode();data+=b" "*(-len(data)%4)
    path.write_bytes(struct.pack("<4sII",b"glTF",2,12+8+len(data)+8+len(binary))+struct.pack("<I4s",len(data),b"JSON")+data+struct.pack("<I4s",len(binary),b"BIN\x00")+binary)
for i,(name,color) in enumerate(zip(names,colors)):
    for kind,n,inner,depth in [("gauge",48,.86,.12),("clock",48,.9,.08),("button",8+i,.15,.2),("icon-base",4+i,.2,.15)]:
        export(out/f"{name}-{kind}.glb",n,inner,depth,color)
