"""Vrai essai : Koalastudio sur un telephone virtuel : ajout, lecture, remplacement, partage, reinstallation."""
import re, subprocess, time, os
os.makedirs('rapport', exist_ok=True)
J=open('rapport/journal.txt','w')
def log(*a):
    t=' '.join(map(str,a)); print(t, flush=True); J.write(t+'\n'); J.flush()
def sh(c, t=120):
    r=subprocess.run(['adb','shell',c],capture_output=True,text=True,timeout=t); return r.stdout+r.stderr
def adb(*a): r=subprocess.run(['adb',*a],capture_output=True,text=True); return (r.stdout+r.stderr).strip()
n=0
def photo(nom):
    global n; n+=1
    open(f'rapport/{n:02d}-{nom}.png','wb').write(subprocess.run(['adb','exec-out','screencap','-p'],capture_output=True).stdout)
def noeuds():
    sh('rm -f /sdcard/u.xml'); sh('uiautomator dump /sdcard/u.xml'); x=sh('cat /sdcard/u.xml'); r=[]
    for m in re.finditer(r'<node [^>]*>',x):
        g=lambda k:(re.search(k+r'="([^"]*)"',m[0]) or ['',''])[1]
        b=list(map(int,re.findall(r'\d+',g('bounds')))) or [0,0,0,0]
        r.append((g('text'),g('content-desc'),g('package'),((b[0]+b[2])//2,(b[1]+b[3])//2)))
    return r
def touche(*textes, paquet=None):
    for t,d,p,(x,y) in noeuds():
        if (t in textes or d in textes) and (paquet is None or paquet in p): sh(f'input tap {x} {y}'); return t or d
P='com.koala.studio'; D='/data/data/com.koala.studio/files/videos'; A='/sdcard/Movies/Koalastudio'
def textes(): return [a or d for a,d,*_ in noeuds() if a or d]
def attendre(t, s=30):
    fin=time.time()+s
    while time.time()<fin:
        if any(t in x for x in textes()): return True
        time.sleep(1.5)
    log('  PAS TROUVE :',t,textes()[:25]); return False
def ouvrir(): sh(f'am start -n {P}/.MainActivity'); time.sleep(4)
def dossier(): log('  dossier :',sh(f'ls -la {D}').strip())
def partager(nom, mime, table):
    adb('push',nom,f'/sdcard/Download/{nom}')
    sh(f'content call --uri content://media --method scan_file --arg /sdcard/Download/{nom}'); time.sleep(3)
    r=sh(f"content query --uri content://media/external/{table} --projection _id:_display_name"); i=re.search(r'_id=(\d+), _display_name='+re.escape(nom),r)
    if not i: log('  introuvable dans la mediatheque',nom,r[:300]); return
    u=f'content://media/external/{table}/{i[1]}'
    log('partage',nom,sh(f'am start -a android.intent.action.SEND -t {mime} --eu android.intent.extra.STREAM {u} -n {P}/.MainActivity').strip().splitlines()[-1]); time.sleep(5)
sh('settings put global hide_error_dialogs 1'); time.sleep(25); touche('Close app','Wait'); time.sleep(5)
log('root',adb('root')); time.sleep(4)
log('Android',sh('getprop ro.build.version.release').strip(),'installation 1.0.3',adb('install','ancien.apk'))
sh(f'appops set --uid {P} MANAGE_EXTERNAL_STORAGE allow'); ouvrir(); attendre('À publier'); photo('ancienne-version')
partager('Episode_5_Ancienne_v1.mp4','video/mp4','video/media'); attendre('Publiée'); log('touche',touche('Publiée')); time.sleep(2); log('  ',textes()); log('  avant :',sh(f'ls -la {A}').strip())
log('mise a jour',adb('install','-r','studio.apk')); ouvrir(); attendre('Publiées'); time.sleep(2); photo('mise-a-jour'); log('  ',textes()); dossier(); log('  ancien dossier :',sh(f'ls -la {A}').strip())
log('GRAND NETTOYAGE',sh('rm -rf /sdcard/Download/* /sdcard/Movies/* /sdcard/DCIM/*')); sh(f'am force-stop {P}'); ouvrir(); attendre('Publiées'); photo('apres-nettoyage'); log('  ',textes())
[sh(f'input tap {x} {y}') for t,d,k,(x,y) in noeuds() if t.startswith('Le ')][:1]; time.sleep(3); photo('fiche-apres-nettoyage'); log('touche',touche('Lire la vidéo')); time.sleep(3); photo('lecture-apres-nettoyage'); sh('input keyevent 4'); time.sleep(2); log('touche',touche('Retour')); time.sleep(2)
partager('Episode_9_Mire_v1.mp4','video/mp4','video/media'); attendre('La mire de test'); time.sleep(3); photo('fiche'); log('  ',textes()); dossier()
log('touche',touche('Lire la vidéo')); time.sleep(3); photo('lecture'); sh('input keyevent 4'); time.sleep(2); photo('retour-lecture')
partager('Sources_test.zip','application/zip','file'); attendre('Fichiers sources de'); log('touche',touche('La mire de test')); time.sleep(1); photo('zip'); log('touche',touche('Ajouter')); time.sleep(3); photo('zip-fini'); log('  ',textes())
partager('Episode_9_Mire_v2.mp4','video/mp4','video/media'); attendre('Remplacer'); photo('remplacer'); log('touche',touche('Remplacer')); time.sleep(4); photo('remplacee'); log('  ',textes()); dossier()
log('touche',touche('Publiée')); time.sleep(2); log('  ',textes()[:6]); log('touche',touche('Envoyer vers TikTok')); time.sleep(4); photo('envoi'); log('  ',textes()[:14]); sh('input keyevent 4'); time.sleep(2)
partager('Episode_3_Brique_de_lait_v1.mp4','video/mp4','video/media'); attendre('La brique de lait'); log('touche',touche('Retour')); time.sleep(3); photo('grille')
log('touche',touche('Ajouter une vidéo')); time.sleep(4); photo('choix-fichier'); sh('input keyevent 4'); time.sleep(2)
log('touche',touche('Idées')); time.sleep(3); photo('idees'); log('  ',textes()[:20]); log('touche',touche('Le feu qui passe au vert')); time.sleep(2); photo('fiche-idee'); log('  ',textes()[:20]); log('touche',touche('Garder')); time.sleep(1); log('touche',touche('Monter celle-ci')); time.sleep(1); photo('monter'); sh('input keyevent 4'); time.sleep(2); photo('idees-apres'); log('touche',touche('Ajouter une idée')); time.sleep(2); photo('idee')
log('desinstallation en gardant les donnees, reinstallation',sh(f'pm uninstall -k {P}').strip(),adb('install','studio.apk')); ouvrir(); time.sleep(3); photo('reinstallee'); log('  ',textes())
log('installation neuve, sans autorisation',adb('uninstall',P),adb('install','studio.apk')); ouvrir(); time.sleep(3); photo('neuve'); log('  ',textes())
log('plantages :',sh('logcat -d -b crash')[-3000:].strip() or 'aucun')
