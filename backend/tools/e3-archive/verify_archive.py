"""Restore a reviewed E3 dump ONLY into disposable databases; produce a private archive.

No connection option to an existing database is accepted. Never promotes identities,
consents, clinical approvals or historical metadata into the active application.
"""
import argparse
import csv
import hashlib
import json
import os
from pathlib import Path
import secrets
import socket
import subprocess
import tempfile
import xml.etree.ElementTree as ET

HERE=Path(__file__).resolve().parent
BACKEND=HERE.parent.parent
TABLES=('users','staff','kb_items','organisations','organisation_languages','chat_sessions','messages','safety_events','access_log','flyway_schema_history')
def call(args,env=None,error=False):
    result=subprocess.run(list(map(str,args)),env=env,capture_output=True)
    if error:
        if result.returncode==0: raise RuntimeError('Expected rejection did not occur')
    elif result.returncode:
        raise RuntimeError((result.stderr+result.stdout).decode('utf-8','replace')[-2000:])
    return result.stdout.decode('utf-8','replace').strip()

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--dump',type=Path,required=True)
    parser.add_argument('--sha256',required=True)
    parser.add_argument('--pg-bin',type=Path,required=True)
    parser.add_argument('--output',type=Path,required=True)
    args=parser.parse_args()
    digest=hashlib.sha256(args.dump.read_bytes()).hexdigest()
    if digest!=args.sha256.lower(): raise RuntimeError('Source SHA256 mismatch')
    args.output.mkdir(parents=True,exist_ok=False)
    # Supplied dump is reviewed SQL, not an installer. Reject executable psql commands.
    for line in args.dump.read_text(encoding='utf-8').splitlines():
        if line.startswith('\\') and not line.startswith(('\\restrict ','\\unrestrict ')) and line!='\\.':
            raise RuntimeError('Unexpected psql command')
    cp=ET.parse(BACKEND/'target/surefire-reports/TEST-tn.chifaa.staff.StaffIntegrationTest.xml').find(".//property[@name='java.class.path']").get('value')
    result={'source_sha256':digest,'mode':'Archive only; all target mappings remain unconfirmed','checks':[]}
    with tempfile.TemporaryDirectory(prefix='isolated-',dir=args.output) as folder:
        temp=Path(folder); data=temp/'cluster'
        env={k:v for k,v in os.environ.items() if not k.upper().startswith('PG')}
        with socket.socket() as probe:
            probe.bind(('127.0.0.1',0));port=probe.getsockname()[1]
        env.update(PGHOST='127.0.0.1',PGPORT=str(port),PGUSER='archive_test',PGPASSWORD=secrets.token_urlsafe(32),PGCLIENTENCODING='UTF8',PGTZ='UTC',PGDATABASE='postgres')
        secret=temp/'password';secret.write_text(env['PGPASSWORD'],encoding='ascii')
        pg=args.pg_bin
        call([pg/'initdb','-D',data,'-U',env['PGUSER'],'-A','scram-sha-256','--pwfile',secret,'--encoding=UTF8','--locale=C'],env)
        secret.unlink()
        ctl=[pg/'pg_ctl','-D',data,'-w']
        try:
            with (temp/'startup.log').open('wb') as log:
                subprocess.run(list(map(str,[*ctl,'-l',temp/'postgres.log','-o',f'-h 127.0.0.1 -p {port}','start'])),env=env,
                    stdin=subprocess.DEVNULL,stdout=log,stderr=log,check=True)
            def sql(db,query):
                return call([pg/'psql','-XqAt','-v','ON_ERROR_STOP=1','-d',db,'-c',query],env)
            for db in ('source','candidate'):sql('postgres','CREATE DATABASE '+db)
            call([pg/'psql','-Xq','-v','ON_ERROR_STOP=1','--single-transaction','-d','source','-f',args.dump.resolve()],env)
            def fingerprints(db,schema):
                return {table:sql(db,f"SELECT count(*)||'/'||md5(coalesce(string_agg(j,'' ORDER BY j),'')) FROM (SELECT to_jsonb(t)::text j FROM {schema}.{table} t) s") for table in TABLES}
            before=fingerprints('source','public')
            sql('source','ALTER SCHEMA public RENAME TO e3_archive')
            archive=args.output.resolve()/'e3_archive.dump'
            call([pg/'pg_dump','--no-owner','--no-privileges','-Fc','--schema=e3_archive','-d','source','-f',archive],env)
            classes=temp/'classes';classes.mkdir()
            call(['javac','-encoding','UTF-8','-cp',cp,'-d',classes,HERE/'ArchiveFlyway.java'])
            call(['java','-cp',str(classes)+os.pathsep+cp,'ArchiveFlyway',BACKEND/'src/main/resources/db/migration'],env)
            call([pg/'pg_restore','--no-owner','--exit-on-error','--single-transaction','-d','candidate',archive],env)
            sql('candidate','REVOKE ALL ON SCHEMA e3_archive FROM PUBLIC; REVOKE ALL ON ALL TABLES IN SCHEMA e3_archive FROM PUBLIC; REVOKE ALL ON ALL SEQUENCES IN SCHEMA e3_archive FROM PUBLIC')
            assert before==fingerprints('candidate','e3_archive')
            result['checks'].append('All ten E3 tables preserved exactly in the archive schema')
            for seq in ('organisation_number','access_log_log_id_seq'):
                assert sql('source',f'SELECT last_value,is_called FROM e3_archive.{seq}')==sql('candidate',f'SELECT last_value,is_called FROM e3_archive.{seq}')
            result['checks'].append('Both E3 sequences preserved')
            assert sql('candidate','SELECT count(*) FROM public.users')=='0'
            assert sql('candidate','SELECT count(*) FROM public.kb_items')=='0'
            assert sql('candidate','SELECT count(*) FROM public.consents')=='0'
            assert sql('candidate','SELECT count(*) FROM public.messages')=='0'
            result['checks'].append('No source identities, consent, clinical approval or conversations promoted')
            assert sql('candidate','SELECT count(*) FROM public.flyway_schema_history WHERE success')=='8'
            assert sql('candidate','SELECT count(*) FROM e3_archive.flyway_schema_history WHERE success')=='2'
            result['checks'].append('Independent target and source Flyway histories remain valid')
            call([pg/'pg_restore','--no-owner','--exit-on-error','--single-transaction','-d','candidate',archive],env,error=True)
            assert before==fingerprints('candidate','e3_archive')
            result['checks'].append('Repeated restore refuses existing schema without modifying archived rows')
            call(['java','-cp',str(classes)+os.pathsep+cp,'ArchiveFlyway',BACKEND/'src/main/resources/db/migration'],env)
            result['checks'].append('Target Flyway migrate/validate still succeeds after archive restore')
            demo=BACKEND.parent/'database/demo.sql'
            call([pg/'psql','-Xq','-v','ON_ERROR_STOP=1','-d','candidate','-f',demo],env)
            assert sql('candidate','SELECT count(*) FROM public.organisations')=='30'
            call([pg/'psql','-Xq','-v','ON_ERROR_STOP=1','-d','candidate','-f',demo],env)
            assert sql('candidate','SELECT count(*) FROM public.organisations')=='30'
            assert sql('candidate',"SELECT nextval('public.organisation_number')")=='130'
            result['checks'].append('Integrated fictional directory seed is repeatable and its next code is collision-free')
            ids={'users':'user_pid','staff':'staff_id','kb_items':'content_id','organisations':'org_id','chat_sessions':'session_id','messages':'message_id','safety_events':'event_id'}
            count=0
            with (args.output/'reconciliation.csv').open('w',encoding='utf-8',newline='') as stream:
                writer=csv.writer(stream); writer.writerow(['source_table','source_id','target_id','decision'])
                for table,key in ids.items():
                    for identifier in sql('candidate',f'SELECT {key} FROM e3_archive.{table} ORDER BY {key}').splitlines():
                        writer.writerow([table,identifier,'','UNCONFIRMED']);count+=1
            assert count==27
            result.update(postgres=sql('candidate','SHOW server_version'),fingerprints=before,unconfirmed_identifiers=count,
                archive_sha256=hashlib.sha256(archive.read_bytes()).hexdigest())
        finally:
            if (data/'postmaster.pid').exists():call([*ctl,'-m','fast','stop'],env)
    result['temporary_cluster_removed']=True
    (args.output/'resultats.json').write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print(json.dumps({'checks':len(result['checks']),'result':'PASS','unconfirmed_identifiers':27}))

if __name__=='__main__':main()
