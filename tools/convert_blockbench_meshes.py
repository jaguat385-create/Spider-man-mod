#!/usr/bin/env python3
"""Convert Blockbench Bedrock mesh projects into runtime mesh data for the Fabric renderer."""
import base64
import json
from pathlib import Path

ROOT = Path(".")
OUT = ROOT / "src/main/resources/assets/fnaf_items"
MESH = OUT / "meshes"
TEX = OUT / "textures/mesh"
ANIM = OUT / "animations"
for folder in (MESH, TEX, ANIM):
    folder.mkdir(parents=True, exist_ok=True)

MODELS = {
    "Alavanca": "alavanca",
    "Porta": "porta",
    "Lanterna": "lanterna",
}

def decode_texture(source, target):
    if not source or not source.startswith("data:image/"):
        raise ValueError(f"Texture source is not an embedded image: {target}")
    header, payload = source.split(",", 1)
    data = base64.b64decode(payload)
    target.write_bytes(data)

for source_name, output_name in MODELS.items():
    source_path = ROOT / f"{source_name}.bbmodel"
    if not source_path.exists():
        raise FileNotFoundError(source_path)
    project = json.loads(source_path.read_text(encoding="utf-8"))
    bone_for_element = {}
    def map_bones(nodes, current_bone=None):
        for node in nodes or []:
            if isinstance(node, str):
                bone_for_element[node] = current_bone
            else:
                next_bone = node.get("name", current_bone)
                map_bones(node.get("children", []), next_bone)
    map_bones(project.get("outliner", []))
    meshes = []
    for element in project.get("elements", []):
        if element.get("type") != "mesh" or element.get("export") is False or element.get("visibility") is False:
            continue
        meshes.append({
            "name": element.get("name", "mesh"),
            "uuid": element.get("uuid", ""),
            "bone": bone_for_element.get(element.get("uuid", "")),
            "origin": element.get("origin", [0, 0, 0]),
            "vertices": element.get("vertices", {}),
            "faces": [
                {"vertices": face.get("vertices", []), "uv": face.get("uv", {}), "texture": face.get("texture", 0)}
                for face in element.get("faces", {}).values()
            ],
        })
    if not meshes:
        raise ValueError(f"No exported mesh elements in {source_path}")
    texture_meta = []
    for index, texture in enumerate(project.get("textures", [])):
        target = TEX / (f"{output_name}_{index}.png" if output_name == "lanterna" else f"{output_name}.png")
        decode_texture(texture.get("source", ""), target)
        texture_meta.append({"file": target.name, "width": texture.get("width", 16), "height": texture.get("height", 16)})
    output = {
        "format": "fnaf_custom_mesh_v1",
        "model": output_name,
        "texture": texture_meta,
        "outliner": project.get("outliner", []),
        "meshes": meshes,
    }
    (MESH / f"{output_name}.json").write_text(json.dumps(output, separators=(",", ":")), encoding="utf-8")

for name in ("Alavanca", "Porta"):
    animation_path = ROOT / f"{name}.animation.json"
    if animation_path.exists():
        target = ANIM / f"{name.lower()}.json"
        target.write_text(animation_path.read_text(encoding="utf-8"), encoding="utf-8")

print("Converted Blockbench mesh assets:")
for name in MODELS.values():
    print(f" - {name}: {MESH / (name + '.json')}")
