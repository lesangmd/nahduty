import hashlib,json,pathlib,sys,subprocess,re
apk=pathlib.Path(sys.argv[1]); out=pathlib.Path(sys.argv[2]); aapt=sys.argv[3]; signer=sys.argv[4]
info=subprocess.check_output([aapt,'dump','badging',str(apk)],text=True)
m=re.search(r"package: name='([^']+)' versionCode='(\d+)' versionName='([^']+)'",info)
assert m and m[1]=='vn.nah.duty', 'Wrong package ID'
cert=subprocess.check_output([signer,'verify','--verbose','--print-certs',str(apk)],text=True)
expected='10926c06a9da1842052dd60da7e80d081211e3089e9e257290013a6f3c10d4e6'
actual=re.findall(r'Signer #\d+ certificate SHA-256 digest: ([0-9a-fA-F]+)',cert)
assert [v.lower() for v in actual]==[expected], 'Wrong signing certificate'
assert re.fullmatch(r'[A-Za-z0-9._-]+',m[3]), 'Invalid version name'
out.mkdir(parents=True,exist_ok=True);dest=out/f'NAH-So-truc-v{m[3]}.apk';dest.write_bytes(apk.read_bytes())
release={'package_id':m[1],'version_code':int(m[2]),'version_name':m[3],'apk_file':dest.name,'sha256':hashlib.sha256(dest.read_bytes()).hexdigest(),'notes':'Cập nhật NAH Sổ trực.'}
(out/'release.json').write_text(json.dumps(release,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
(out/'SHA256SUMS.txt').write_text(f"{release['sha256']}  {dest.name}\n")
print(json.dumps(release,ensure_ascii=False,indent=2))
