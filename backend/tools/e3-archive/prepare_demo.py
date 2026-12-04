"""Prepare a NEW private demo cluster, never connect to an existing database."""
import argparse,base64,json,os,secrets,socket,subprocess
from pathlib import Path
import xml.etree.ElementTree as ET
from verify_archive import call

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--state-dir',type=Path,required=True)
    p.add_argument('--pg-bin',type=Path,required=True)
    args=p.parse_args()
    state=args.state_dir.resolve();state.mkdir(parents=True,exist_ok=False)
    backend=Path(__file__).resolve().parents[2]
    pg=args.pg_bin.resolve();data=state/'postgres'
    with socket.socket() as probe:
        probe.bind(('127.0.0.1',0));port=probe.getsockname()[1]
    env={k:v for k,v in os.environ.items() if not k.upper().startswith('PG')}
    env.update(PGHOST='127.0.0.1',PGPORT=str(port),PGUSER='demo_owner',PGPASSWORD=secrets.token_urlsafe(32),PGDATABASE='postgres',PGCLIENTENCODING='UTF8',PGTZ='UTC')
    secret=state/'init-password';secret.write_text(env['PGPASSWORD'],encoding='ascii')
    ctl=[pg/'pg_ctl','-D',data,'-w']
    try:
        call([pg/'initdb','-D',data,'-U',env['PGUSER'],'-A','scram-sha-256','--pwfile',secret,'--encoding=UTF8','--locale=C'],env)
        secret.unlink()
        with (state/'startup.log').open('wb') as log:
            subprocess.run(list(map(str,[*ctl,'-l',state/'postgres.log','-o',f'-h 127.0.0.1 -p {port}','start'])),
                env=env,stdin=subprocess.DEVNULL,stdout=log,stderr=log,check=True)
        def sql(q):return call([pg/'psql','-XqAt','-v','ON_ERROR_STOP=1','-d','candidate','-c',q],env)
        call([pg/'createdb','candidate'],env)
        cp=ET.parse(backend/'target/surefire-reports/TEST-tn.chifaa.staff.StaffIntegrationTest.xml').find(".//property[@name='java.class.path']").get('value')
        jdk=Path(os.environ['JAVA_HOME'])/'bin';classes=state/'classes';classes.mkdir()
        call([jdk/'javac','-encoding','UTF-8','-cp',cp,'-d',classes,Path(__file__).with_name('ArchiveFlyway.java')])
        call([jdk/'java','-cp',str(classes)+os.pathsep+cp,'ArchiveFlyway',backend/'src/main/resources/db/migration'],env)
        call([pg/'psql','-Xq','-v','ON_ERROR_STOP=1','--single-transaction','-d','candidate','-f',backend.parent/'database/demo.sql'],env)
        counts={table:int(sql('SELECT count(*) FROM '+table)) for table in ('flyway_schema_history','organisations','users','messages')}
        assert counts==dict(flyway_schema_history=8,organisations=30,users=0,messages=0),counts
        config={'CHIFAA_DB_URL':f'jdbc:postgresql://127.0.0.1:{port}/candidate','CHIFAA_DB_USER':env['PGUSER'],'CHIFAA_DB_PASSWORD':env['PGPASSWORD'],
            'CHIFAA_PHONE_KEY':base64.b64encode(secrets.token_bytes(32)).decode(),'CHIFAA_LOOKUP_KEY':base64.b64encode(secrets.token_bytes(32)).decode(),
            'CHIFAA_DEMO_STAFF_PASSWORD':secrets.token_urlsafe(24),'SPRING_PROFILES_ACTIVE':'demo-seed','CHIFAA_DEMO_OTP':'true'}
        (state/'private-environment.json').write_text(json.dumps(config,indent=2),encoding='utf-8')
        (state/'resultats.json').write_text(json.dumps({'counts':counts,'port':port,'archive_imported':False,'catalogues':'TEST_SOURCE_1..5 / TEST_TRIGGER_1..7, fictional only'},indent=2),encoding='utf-8')
        print(json.dumps({'new_demo_database':'PASS','counts':counts,'archive_imported':False}))
    finally:
        if secret.exists():secret.unlink()
        if (data/'postmaster.pid').exists():call([*ctl,'-m','fast','stop'],env)

if __name__=='__main__':main()
