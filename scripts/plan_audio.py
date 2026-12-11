# Plans the URLs for one Commons file's audio (used by fetch_free_adhan.sh).
"""Prints the URLs to fetch for a Commons file's audio: one MP3, or a DASH init segment and its chunks."""
import json,sys,urllib.request,urllib.parse,re
UA={"User-Agent":"cleanyourtv-wallpaper-fetch/1.0"}
get=lambda u: urllib.request.urlopen(urllib.request.Request(u,headers=UA),timeout=30).read()
t=sys.argv[1]
q=urllib.parse.urlencode({"action":"query","format":"json","prop":"videoinfo","viprop":"derivatives|url","titles":t})
info=list(json.loads(get("https://commons.wikimedia.org/w/api.php?"+q))["query"]["pages"].values())[0]['videoinfo'][0]
if t.endswith('.mp3'): print(info['url']); sys.exit()
mp3=[d['src'] for d in info['derivatives'] if d['src'].endswith('.mp3')]
if mp3: print(mp3[0]); sys.exit()
mpd=[d['src'] for d in info['derivatives'] if d['src'].endswith('.mpd')][0]
x=get(mpd).decode(); base=mpd.rsplit('/',1)[0]+'/'
a=re.search(r'<AdaptationSet[^>]*contentType="audio".*?</AdaptationSet>',x,re.S).group(0)
rid=re.search(r'<Representation id="(\d+)"',a).group(1)
init=re.search(r'initialization="([^"]+)"',a).group(1).replace('$RepresentationID$',rid)
media=re.search(r'media="([^"]+)"',a).group(1).replace('$RepresentationID$',rid)
n=sum(1+int((re.search(r'r="(\d+)"',s) or [0,0])[1]) for s in re.findall(r'<S [^>]*/>',a))
print(base+init)
for i in range(1,n+1): print(base+media.replace('$Number%05d$','%05d'%i))
