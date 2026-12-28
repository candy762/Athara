//! PLATEAU CityGML buildings -> compact GeoJSON for MapLibre fill-extrusion.
//! Streams the input, so memory stays low on a phone.
//! usage: tilegen <output.geojson> <input.gml>...
use quick_xml::{events::Event, Reader};
use std::{
    collections::HashSet,
    env,
    error::Error,
    fs::File,
    io::{BufRead, BufReader, BufWriter, Write},
};

type Ring = Vec<(f64, f64)>; // (lon, lat)

#[derive(Default)]
struct Building {
    height: Option<f64>,
    floors: Option<u32>,
    footprint: Vec<Vec<Ring>>, // lod0FootPrint polygons
    roof_edge: Vec<Vec<Ring>>, // lod0RoofEdge polygons
}

/// EPSG:6697 posList is "lat lon z ..."; GeoJSON wants lon, lat.
fn ring(text: &str) -> Option<Ring> {
    let v: Vec<f64> = text
        .split_whitespace()
        .map(str::parse)
        .collect::<Result<_, _>>()
        .ok()?;
    (v.len() >= 12 && v.len() % 3 == 0).then(|| v.chunks(3).map(|c| (c[1], c[0])).collect())
}

/// Rule-based colour by height. A guess for looks, not surveyed data.
fn colour(h: f64) -> &'static str {
    if h >= 60.0 {
        "#9fb4c7"
    } else if h >= 20.0 {
        "#c9c4ba"
    } else {
        "#d8cbb8"
    }
}

fn write_building(out: &mut impl Write, b: &Building, count: &mut u32) -> std::io::Result<bool> {
    let polys = if b.footprint.is_empty() {
        &b.roof_edge
    } else {
        &b.footprint
    };
    if polys.is_empty() {
        return Ok(false);
    }
    // -9999 means "unknown" in PLATEAU: fall back to floors, then one low storey pair.
    let h = b
        .height
        .filter(|h| *h > 0.0)
        .or(b
            .floors
            .filter(|f| *f > 0 && *f < 200)
            .map(|f| f as f64 * 3.2))
        .unwrap_or(6.0);
    let coords: Vec<String> = polys
        .iter()
        .map(|p| {
            let rings: Vec<String> = p
                .iter()
                .map(|r| {
                    let pts: Vec<String> =
                        r.iter().map(|(x, y)| format!("[{x:.6},{y:.6}]")).collect();
                    format!("[{}]", pts.join(","))
                })
                .collect();
            format!("[{}]", rings.join(","))
        })
        .collect();
    if *count > 0 {
        out.write_all(b",")?;
    }
    write!(
        out,
        r#"{{"type":"Feature","properties":{{"h":{h:.1},"c":"{}"}},"geometry":{{"type":"MultiPolygon","coordinates":[{}]}}}}"#,
        colour(h),
        coords.join(",")
    )?;
    *count += 1;
    Ok(true)
}

/// Appends one CityGML file's buildings; `seen` drops buildings repeated across files.
fn convert(
    input: impl BufRead,
    out: &mut impl Write,
    seen: &mut HashSet<Vec<u8>>,
    count: &mut u32,
    skipped: &mut u32,
) -> Result<(), Box<dyn Error>> {
    let mut xml = Reader::from_reader(input);
    xml.config_mut().trim_text(true);
    let (mut buf, mut text) = (Vec::new(), String::new());
    let (mut building, mut lod0): (Option<Building>, Option<bool>) = (None, None); // lod0: Some(true)=footprint
    let mut depth = 0u32;
    let mut duplicate = false;
    loop {
        match xml.read_event_into(&mut buf)? {
            Event::Start(e) => {
                text.clear();
                match e.local_name().as_ref() {
                    // BuildingPart etc. stay inside the parent Building.
                    b"Building" => {
                        depth += 1;
                        if depth == 1 {
                            building = Some(Building::default());
                            let id = e
                                .attributes()
                                .flatten()
                                .find(|a| a.key.local_name().as_ref() == b"id");
                            duplicate = id.is_some_and(|a| !seen.insert(a.value.into_owned()));
                        }
                    }
                    b"lod0FootPrint" => lod0 = Some(true),
                    b"lod0RoofEdge" => lod0 = Some(false),
                    b"Polygon" => {
                        if let (Some(b), Some(foot)) = (building.as_mut(), lod0) {
                            if foot {
                                b.footprint.push(vec![])
                            } else {
                                b.roof_edge.push(vec![])
                            }
                        }
                    }
                    _ => {}
                }
            }
            Event::Text(t) => text.push_str(&t.unescape()?),
            Event::End(e) => {
                match e.local_name().as_ref() {
                    b"measuredHeight" => {
                        if let Some(b) = building.as_mut() {
                            b.height = text.parse().ok();
                        }
                    }
                    b"storeysAboveGround" => {
                        if let Some(b) = building.as_mut() {
                            b.floors = text.parse().ok();
                        }
                    }
                    b"posList" => {
                        if let (Some(b), Some(foot)) = (building.as_mut(), lod0) {
                            let polys = if foot {
                                &mut b.footprint
                            } else {
                                &mut b.roof_edge
                            };
                            if let (Some(p), Some(r)) = (polys.last_mut(), ring(&text)) {
                                p.push(r);
                            }
                        }
                    }
                    b"lod0FootPrint" | b"lod0RoofEdge" => lod0 = None,
                    b"Building" => {
                        depth -= 1;
                        if depth == 0 {
                            if let Some(mut b) = building.take().filter(|_| !duplicate) {
                                b.footprint.retain(|p| !p.is_empty());
                                b.roof_edge.retain(|p| !p.is_empty());
                                if !write_building(out, &b, count)? {
                                    *skipped += 1;
                                }
                            }
                        }
                    }
                    _ => {}
                }
                text.clear();
            }
            Event::Eof => break,
            _ => {}
        }
        buf.clear();
    }
    Ok(())
}

fn main() -> Result<(), Box<dyn Error>> {
    let args: Vec<String> = env::args().collect();
    if args.len() < 3 {
        return Err("usage: tilegen <output.geojson> <input.gml>...".into());
    }
    let mut out = BufWriter::new(File::create(&args[1])?);
    out.write_all(br#"{"type":"FeatureCollection","features":["#)?;
    let (mut seen, mut count, mut skipped) = (HashSet::new(), 0, 0);
    for path in &args[2..] {
        convert(
            BufReader::new(File::open(path)?),
            &mut out,
            &mut seen,
            &mut count,
            &mut skipped,
        )?;
    }
    out.write_all(b"]}")?;
    out.flush()?;
    eprintln!("{count} buildings written, {skipped} skipped (no LOD0 outline)");
    if count == 0 {
        return Err("no buildings converted".into());
    }
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn converts_once_and_falls_back_to_floors() {
        let gml = br#"<m><bldg:Building gml:id="a"><bldg:measuredHeight>-9999</bldg:measuredHeight>
<bldg:storeysAboveGround>10</bldg:storeysAboveGround><bldg:lod0RoofEdge><gml:Polygon>
<gml:posList>35.681 139.767 0 35.681 139.768 0 35.682 139.768 0 35.681 139.767 0</gml:posList>
</gml:Polygon></bldg:lod0RoofEdge></bldg:Building></m>"#;
        let (mut out, mut seen, mut count, mut skipped) = (Vec::new(), HashSet::new(), 0, 0);
        for _ in 0..2 {
            convert(&gml[..], &mut out, &mut seen, &mut count, &mut skipped).unwrap();
        }
        let json = String::from_utf8(out).unwrap();
        assert_eq!((count, skipped), (1, 0));
        assert!(json.contains(r#""h":32.0"#));
        assert!(json.contains("[139.767000,35.681000]"));
    }
}
