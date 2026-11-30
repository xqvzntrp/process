#!/usr/bin/env python3
"""Independent PDF verification with Python's standard library and Poppler.
Run after mvn package; artifacts go under target/pdf-verification.
This test script inspects XML solely as an independent content oracle.
"""
import hashlib
import json
from pathlib import Path
import re
import subprocess
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / 'target/pdf-verification'
NS = '{http://www.omg.org/spec/BPMN/20100524/MODEL}'
OQ = '{urn:process-understanding:open-questions}'


def command(*args):
    return subprocess.run(args, cwd=ROOT, capture_output=True, check=True).stdout


def compact(text):
    return re.sub(r'\s+', '', text)


def verify(xml, pdf):
    invocation = ['java', '-cp', str(ROOT / 'target/classes'),
                  'local.dev.mavenproject7process.Main', str(xml), '--pdf', str(pdf)]
    command(*invocation)
    first = pdf.read_bytes()
    command(*invocation)
    assert first == pdf.read_bytes(), f'Non-repeatable PDF: {xml}'
    info = command('pdfinfo', '-box', str(pdf)).decode()
    extracted = command('pdftotext', '-raw', str(pdf), '-').decode()
    # Continuation headings may occur inside a long block; they are presentation.
    cleaned = re.sub(r'(?m)^(?:Open questions|Documentation|Lane register|Flow register)'
                     r'(?: \(continued\))?\s*$', '', extracted)
    cleaned = compact(cleaned)
    tree = ET.parse(xml)
    elements = list(tree.iter())
    scopes = sum(e.tag in (NS + 'process', NS + 'subProcess') for e in elements)
    pages = int(re.search(r'^Pages:\s+(\d+)', info, re.M)[1])
    assert pages == scopes, f'Missing scope pages: {xml}'
    verified = 0
    for element in elements:
        tag = element.tag.removeprefix(NS)
        # Definitions and lane sets are metadata, not diagram/register entries.
        if tag not in ('definitions', 'laneSet'):
            for attribute in ('id', 'name'):
                value = element.get(attribute)
                if value:
                    assert compact(value) in cleaned, f'Missing {attribute}: {value} in {pdf}'
                    verified += 1
        if element.tag in (NS + 'documentation', NS + 'conditionExpression', OQ + 'question'):
            value = compact(''.join(element.itertext()))
            assert value in cleaned, f'Missing knowledge: {value[:100]} in {pdf}'
            verified += 1
        if element.tag == NS + 'flowNodeRef':
            value = compact('Member: ' + element.text.strip())
            assert value in cleaned, f'Missing lane member: {value}'
            verified += 1
        if element.tag == NS + 'sequenceFlow':
            for prefix, attr in [('From:', 'sourceRef'), ('To:', 'targetRef')]:
                assert compact(prefix + element.get(attr)) in cleaned, f'Missing endpoint: {pdf}'
                verified += 1
    boxes = ET.fromstring(command('pdftotext', '-bbox-layout', str(pdf), '-'))
    htmlns = {'h': 'http://www.w3.org/1999/xhtml'}
    words = 0
    for page in boxes.findall('.//h:page', htmlns):
        width, height = float(page.get('width')), float(page.get('height'))
        assert width <= 14400 and height <= 14400, f'Page exceeds PDF 1.4 dimensions: {pdf}'
        active = []
        word_elements = sorted(page.findall('.//h:word', htmlns), key=lambda w: float(w.get('yMin')))
        for word in word_elements:
            a = {k: float(v) for k, v in word.attrib.items()}
            assert a['xMin'] >= 0 and a['yMin'] >= 0 and a['xMax'] <= width and a['yMax'] <= height, \
                f'Clipped word: {word.text} in {pdf}'
            active = [previous for previous in active if previous['yMax'] > a['yMin'] + 0.5]
            for previous in active:
                dx = min(a['xMax'], previous['xMax']) - max(a['xMin'], previous['xMin'])
                dy = min(a['yMax'], previous['yMax']) - max(a['yMin'], previous['yMin'])
                area = min((a['xMax']-a['xMin'])*(a['yMax']-a['yMin']),
                           (previous['xMax']-previous['xMin'])*(previous['yMax']-previous['yMin']))
                assert not (dx > 0 and dy > 0 and area > 0 and dx*dy/area > 0.25), \
                    f'Overlapping word rectangles near {word.text} in {pdf}'
            active.append(a)
            words += 1
    # Render every page through a second Poppler utility, at contact-sheet size.
    command('pdftoppm', '-scale-to', '900', '-png', str(pdf), str(pdf.with_suffix('')))
    return {'model': str(xml.relative_to(ROOT)), 'pdf': str(pdf.relative_to(ROOT)),
            'sha256': hashlib.sha256(first).hexdigest(), 'pages': pages,
            'knowledge_checks': verified, 'bounded_words': words,
            'repeatable': True, 'poppler_rendered': True, 'overlapping_words': 0}


def main():
    OUTPUT.mkdir(parents=True, exist_ok=True)
    results = []
    for xml in sorted((ROOT / 'examples').rglob('*.xml')):
        pdf = OUTPUT / ('_'.join(xml.relative_to(ROOT / 'examples').parts)).replace('.xml', '.pdf')
        result = verify(xml, pdf)
        results.append(result)
        print(f"PASS {xml.name}: {result['pages']} pages, {result['knowledge_checks']} content checks", flush=True)
    report = {'models': len(results), 'pages': sum(r['pages'] for r in results),
              'knowledge_checks': sum(r['knowledge_checks'] for r in results),
              'bounded_words': sum(r['bounded_words'] for r in results), 'results': results}
    (OUTPUT / 'verification.json').write_text(json.dumps(report, indent=2) + '\n')
    print(f"PASS Poppler verification: {report['models']} PDFs / {report['pages']} pages; "
          f"{report['knowledge_checks']} content checks; {report['bounded_words']} words within page bounds")


if __name__ == '__main__':
    main()
