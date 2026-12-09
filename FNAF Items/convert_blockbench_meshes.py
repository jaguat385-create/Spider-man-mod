#!/usr/bin/env python3
"""Convert Blockbench cuboids into explicit cube records; never triangulate model geometry."""
import base64, json
from pathlib import Path

ROOT = Path('.')
SOURCE = ROOT / 'FNAF Items'
OUT = ROOT / 'src/main/resources/assets/fnaf_items'
CUBE_DIR = OUT / 'meshes'
TEX = OUT / 'textures/mesh'
ANIM = OUT / 'animations'
for folder in (CUBE_DIR, TEX, ANIM):
    folder.mkdir(parents=True, exist_ok=True)

SOURCES = {
    'alavanca': ('Alavanca.bbmodel', 'Alavanca.geo.json'),
    'porta': ('Porta.bbmodel', 'Porta.geo.json'),
    'lanterna': ('Lanterna.bbmodel', 'Lanterna.model.json'),
}

def write_textures(project, name):
    meta = []
    for i, tex in enumerate(project.get('textures', [])):
        target = TEX / (f'{name}_{i}.png' if name == 'lanterna' else f'{name}.png')
        src = tex.get('source', '')
        if not src.startswith('data:image/'):
            raise ValueError(f'Missing embedded texture for {name}: {i}')
        target.write_bytes(base64.b64decode(src.split(',', 1)[1]))
        # Blockbench stores the PNG at a higher pixel density than its UV canvas.
        # Use the project's UV resolution (e.g. 64x64 for a 128x128 PNG), otherwise
        # normalized UVs address only a fraction of the texture in the runtime renderer.
        resolution = project.get('resolution', {})
        if name == 'lanterna':
            # The flashlight UV canvas is 32x32 even though its PNGs are 64x64.
            # Runtime UV normalization must use the UV canvas dimensions.
            texture_width = tex.get('uv_width', resolution.get('width', tex.get('width', 16)))
            texture_height = tex.get('uv_height', resolution.get('height', tex.get('height', 16)))
        else:
            texture_width = resolution.get('width', tex.get('uv_width', tex.get('width', 16)))
            texture_height = resolution.get('height', tex.get('uv_height', tex.get('height', 16)))
        meta.append({'file': target.name, 'width': texture_width, 'height': texture_height})
    if not meta:
        raise ValueError(f'No embedded texture found for {name}')
    return meta

def bedrock_uv(uv):
    result = {}
    if not isinstance(uv, dict):
        return result
    for side, face in uv.items():
        if isinstance(face, dict) and 'uv' in face and 'uv_size' in face:
            result[side.lower()] = {
                'uv': [float(x) for x in face['uv']],
                'size': [float(x) for x in face['uv_size']],
                'rotation': int(face.get('uv_rotation', 0))
            }
    return result

def blockbench_uv(faces):
    result = {}
    for side, face in faces.items():
        uv = face.get('uv')
        if uv and len(uv) == 4:
            result[side.lower()] = {
                'uv': [float(uv[0]), float(uv[1])],
                'size': [float(uv[2])-float(uv[0]), float(uv[3])-float(uv[1])],
                'rotation': int(face.get('rotation', 0))
            }
    return result

def convert_bedrock(path):
    geometry = json.loads(path.read_text(encoding='utf-8'))['minecraft:geometry'][0]
    cubes = []
    for bone in geometry.get('bones', []):
        bone_name = bone.get('name', '')
        if 'hitbox' in bone_name.lower():
            continue
        for cube in bone.get('cubes', []):
            origin, size = cube.get('origin'), cube.get('size')
            if origin is None or size is None:
                continue
            cubes.append({
                'from': [float(v) for v in origin],
                'to': [float(origin[i]) + float(size[i]) for i in range(3)],
                'pivot': [float(v) for v in cube.get('pivot', bone.get('pivot', [0,0,0]))],
                'rotation': [float(v) for v in cube.get('rotation', [0,0,0])],
                'bone': bone_name,
                'faces': bedrock_uv(cube.get('uv', {}))
            })
    bones = [{k:b[k] for k in ('name','parent','pivot','rotation') if k in b}
             for b in geometry.get('bones', [])]
    return cubes, bones, geometry.get('description', {})

def convert_blockbench_json(path):
    root = json.loads(path.read_text(encoding='utf-8'))
    cubes = []
    for element in root.get('elements', []):
        start, end = element.get('from'), element.get('to')
        if start is None or end is None:
            continue
        rotation = element.get('rotation', {})
        if 'angle' in rotation:
            values = [0.0,0.0,0.0]
            values['xyz'.index(rotation.get('axis', 'y'))] = float(rotation['angle'])
        else:
            values = [float(rotation.get(axis, 0)) for axis in 'xyz']
        pivot = rotation.get('origin', [(float(start[i])+float(end[i]))/2 for i in range(3)])
        cubes.append({
            'from': [float(v) for v in start],
            'to': [float(v) for v in end],
            'pivot': [float(v) for v in pivot],
            'rotation': values,
            'bone': None,
            'faces': blockbench_uv(element.get('faces', {}))
        })
    return cubes, root

for name, (texture_project, model_file) in SOURCES.items():
    project = json.loads((SOURCE/texture_project).read_text(encoding='utf-8'))
    texture_meta = write_textures(project, name)
    if name in ('alavanca', 'porta'):
        cubes, bones, description = convert_bedrock(SOURCE/model_file)
        texture_width = description.get('texture_width', texture_meta[0]['width'])
        texture_height = description.get('texture_height', texture_meta[0]['height'])
    else:
        cubes, model = convert_blockbench_json(SOURCE/model_file)
        bones = []
        texture_width, texture_height = model.get('texture_size', [texture_meta[0]['width'], texture_meta[0]['height']])
        display = model.get('display', {})
        if display:
            item_model_dir = OUT/'models/item'
            item_model_dir.mkdir(parents=True, exist_ok=True)
            (item_model_dir/'lanterna.json').write_text(
                json.dumps({'parent':'minecraft:builtin/entity','display':display}, separators=(',',':')),
                encoding='utf-8')
    if not cubes:
        raise ValueError(f'No cuboids found in {model_file}')
    output = {
        'format': 'fnaf_cubes_v1',
        'model': name,
        'texture': texture_meta,
        'texture_size': [int(texture_width), int(texture_height)],
        'bones': bones,
        'cubes': cubes
    }
    (CUBE_DIR/f'{name}.json').write_text(json.dumps(output, separators=(',',':')), encoding='utf-8')

for name in ('Alavanca', 'Porta'):
    path = SOURCE/f'{name}.animation.json'
    if path.exists():
        (ANIM/f'{name.lower()}.json').write_text(path.read_text(encoding='utf-8'), encoding='utf-8')

def box_bounds(cube):
    origin, size = cube['origin'], cube['size']
    values = [[float(origin[i]), float(origin[i])+float(size[i])] for i in range(3)]
    return [min(values[i]) for i in range(3)] + [max(values[i]) for i in range(3)]

def minecraft_box(bounds):
    x0,y0,z0,x1,y1,z1 = bounds
    return [0.5+x0/16, y0/16, 0.5-z1/16, 0.5+x1/16, y1/16, 0.5-z0/16]

lever_geometry = json.loads((SOURCE/'Alavanca.geo.json').read_text(encoding='utf-8'))['minecraft:geometry'][0]
lever_hitbox = next(b for b in lever_geometry['bones'] if b.get('name','').lower() == 'hitbox')
lever_boxes = [minecraft_box(box_bounds(c)) for c in lever_hitbox.get('cubes', [])]
door_geometry = json.loads((SOURCE/'Porta.geo.json').read_text(encoding='utf-8'))['minecraft:geometry'][0]
door_bone = next(b for b in door_geometry['bones'] if b.get('name') == 'Porta')
door_boxes = [minecraft_box(box_bounds(c)) for c in door_bone.get('cubes', [])]

lines = [
    'package br.com.fnafitems;', '',
    'import net.minecraft.world.phys.shapes.Shapes;',
    'import net.minecraft.world.phys.shapes.VoxelShape;', '',
    '/** Generated collision shapes from the supplied Blockbench Hitbox/Porta geometry. */',
    'public final class FnafModelHitboxes {',
    '    private FnafModelHitboxes() {}'
]
for key, boxes in [('ALAVANCA', lever_boxes), ('PORTA', door_boxes)]:
    lines.append(f'    public static final VoxelShape {key} = combine(new double[][]{{')
    for box in boxes:
        lines.append('            {' + ', '.join(f'{v:.10f}D' for v in box) + '},')
    lines.append('    });')
lines += [
    '', '    private static VoxelShape combine(double[][] boxes) {',
    '        VoxelShape result = Shapes.empty();',
    '        for (double[] box : boxes) result = Shapes.or(result, Shapes.box(box[0], box[1], box[2], box[3], box[4], box[5]));',
    '        return result;', '    }', '}', ''
]
generated = ROOT/'src/main/java/br/com/fnafitems/FnafModelHitboxes.java'
generated.parent.mkdir(parents=True, exist_ok=True)
generated.write_text('\n'.join(lines), encoding='utf-8')

print('Converted explicit cuboids:')
for name in SOURCES:
    data = json.loads((CUBE_DIR/f'{name}.json').read_text())
    print(f"{name}: {len(data['cubes'])} cubes")
