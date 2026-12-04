"""Run from repository root, after Maven tests, with an already booted emulator."""
from pathlib import Path
import os
import shutil
import subprocess
import sys
import xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[3]
def jdk_tool(name):
    executable=name+('.exe' if os.name=='nt' else '')
    home=os.environ.get('JAVA_HOME')
    candidate=Path(home)/'bin'/executable if home else None
    if candidate and candidate.is_file(): return str(candidate)
    located=shutil.which(executable)
    if not located: raise SystemExit('Configure JAVA_HOME with a JDK (17 or later): '+executable+' missing')
    return located
cp=ET.parse(root/'backend/target/surefire-reports/TEST-tn.chifaa.staff.StaffIntegrationTest.xml').find(".//property[@name='java.class.path']").get('value')
classes=root/'backend/target/integration-ui/classes';classes.mkdir(parents=True,exist_ok=True)
sources=list(Path(__file__).parent.glob('*.java'))+[root/'app/src/androidTest/fixtures'/name for name in ('E1DeviceCheck.java','B2DeviceCheck.java')]
subprocess.run([jdk_tool('javac'),'-encoding','UTF-8','-cp',cp,'-d',str(classes),*map(str,sources)],check=True)
suite=sys.argv[3] if len(sys.argv)>3 else 'staff'
entry={'staff':'StaffLiveReceipt','e1':'E1DeviceCheck','b2':'B2DeviceCheck'}[suite]
result=subprocess.run([jdk_tool('java'),'-cp',str(classes)+os.pathsep+cp,'tn.chifaa.'+entry,sys.argv[1],sys.argv[2]],cwd=root)
sys.exit(result.returncode)
