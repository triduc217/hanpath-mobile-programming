"""Ghép ảnh OpenMoji với từ vựng HSK (bản 1.7).

Nguồn ảnh: OpenMoji 17.0.0 (https://openmoji.org, gói npm "openmoji"), giấy phép CC BY-SA 4.0
(bản giấy phép ở docs/design/licenses/OpenMoji-CC-BY-SA-4.0.txt). Ảnh trong app là bản chuyển sang WebP 256px,
không sửa nội dung hình; cùng giấy phép CC BY-SA 4.0.

Cách ghép: chỉ khớp ĐÚNG tên hình (annotation) với nghĩa tiếng Anh của từ, qua bảng đồng nghĩa SYN chọn tay;
không khớp theo thẻ phụ (tags) vì dễ sai nghĩa. HSK 1–3 lấy 2 nghĩa đầu và đã soát tay từng cặp;
HSK 4–7 chỉ lấy danh từ, nghĩa đầu tiên, bỏ các nghĩa tiếng Anh nhập nhằng (AMBIG). BLOCK là các cặp soát thấy sai.

Chạy:  npm pack openmoji@17.0.0 && tar xzf openmoji-17.0.0.tgz
       OPENMOJI=./package python3 match_openmoji.py   (ra matches.json; bước chuyển WebP ở cuối file)
"""
import json, re, glob, collections, os
OM=os.environ.get('OPENMOJI', '/tmp/om_pkg/x/package')
om=json.load(open(f'{OM}/data/openmoji.json'))
ann={}
group={}
for e in om:
    if e.get('skintone'): continue
    if e['group'] in ('component',): continue
    a=e['annotation'].lower().strip()
    ann.setdefault(a, e['hexcode']); group.setdefault(e['hexcode'], e['group'])
    if a.startswith('flag: '):
        ann.setdefault(a[6:], e['hexcode'])
# Từ đồng nghĩa: nghĩa tiếng Anh trong dữ liệu HSK -> tên hình OpenMoji (chọn tay, chỉ những cặp rõ nghĩa)
SYN = {
 'rice':'cooked rice','cooked rice':'cooked rice','tea':'teacup without handle','water':'droplet','book':'closed book',
 'phone':'mobile phone','telephone':'telephone','mobile phone':'mobile phone','cell phone':'mobile phone','car':'automobile',
 'plane':'airplane','airplane':'airplane','aeroplane':'airplane','train':'train','taxi':'taxi','bus':'bus','bicycle':'bicycle','bike':'bicycle',
 'ship':'ship','boat':'sailboat','subway':'metro','doctor':'health worker','teacher':'teacher','student':'student',
 'hospital':'hospital','school':'school','sun':'sun','moon':'crescent moon','rain':'cloud with rain','snow':'snowflake',
 'computer':'laptop','tv':'television','television':'television','clothes':'t-shirt','clothing':'t-shirt','money':'money bag',
 'house':'house','home':'house with garden','family':'family','cup':'cup with straw','glass':'glass of milk','milk':'glass of milk',
 'coffee':'hot beverage','fruit':'red apple','apple':'red apple','banana':'banana','watermelon':'watermelon','grape':'grapes','grapes':'grapes',
 'egg':'egg','chicken':'chicken','fish':'fish','meat':'cut of meat','beef':'cut of meat','noodles':'steaming bowl','noodle':'steaming bowl',
 'dumpling':'dumpling','bread':'bread','cake':'shortcake','candy':'candy','sugar':'candy','ice cream':'ice cream','beer':'beer mug','wine':'wine glass','alcohol':'wine glass',
 'dog':'dog','cat':'cat','horse':'horse','bird':'bird','pig':'pig','cow':'cow','sheep':'ewe','monkey':'monkey','tiger':'tiger','panda':'panda',
 'rabbit':'rabbit','mouse':'mouse','rat':'rat','snake':'snake','dragon':'dragon','bear':'bear','elephant':'elephant','duck':'duck','insect':'bug',
 'flower':'tulip','tree':'deciduous tree','grass':'herb','leaf':'leaf fluttering in wind','mountain':'mountain','river':'water wave','sea':'water wave','ocean':'water wave',
 'star':'star','cloud':'cloud','wind':'wind face','fire':'fire','snowman':'snowman','umbrella':'umbrella','rainbow':'rainbow',
 'clock':'alarm clock','time':'stopwatch','calendar':'calendar','key':'key','door':'door','window':'window','bed':'bed','chair':'chair','table':'table',
 'pen':'pen','pencil':'pencil','paper':'page facing up','page':'page facing up','newspaper':'newspaper','map':'world map','photo':'camera','photograph':'camera','camera':'camera',
 'picture':'framed picture','painting':'framed picture','music':'musical note','song':'musical notes','movie':'clapper board','film':'clapper board','ball':'soccer ball',
 'football':'soccer ball','soccer':'soccer ball','basketball':'basketball','game':'video game','gift':'wrapped gift','present':'wrapped gift','box':'package',
 'bag':'handbag','shoe':'running shoe','shoes':'running shoe','hat':'billed cap','glasses':'glasses','eye':'eye','eyes':'eyes','ear':'ear','nose':'nose','mouth':'mouth',
 'hand':'raised hand','foot':'foot','leg':'leg','tooth':'tooth','heart':'red heart','brain':'brain','body':'person standing','head':'bust in silhouette',
 'man':'man','woman':'woman','child':'child','children':'children crossing','boy':'boy','girl':'girl','baby':'baby','old person':'older person','person':'person standing','people':'people hugging',
 'friend':'people hugging','police':'police officer','policeman':'police officer','cook':'cook','chef':'cook','farmer':'farmer','worker':'factory worker','singer':'singer',
 'shop':'convenience store','store':'convenience store','supermarket':'shopping cart','restaurant':'fork and knife with plate','hotel':'hotel','bank':'bank','office':'office building',
 'park':'national park','library':'books','airport':'airplane departure','station':'station','road':'motorway','bridge':'bridge at night','city':'cityscape','village':'houses',
 'country':'globe showing asia-australia','world':'globe showing europe-africa','earth':'globe showing europe-africa','china':'china','america':'united states','usa':'united states',
 'japan':'japan','england':'united kingdom','britain':'united kingdom','france':'france','germany':'germany','korea':'south korea','vietnam':'vietnam','russia':'russia',
 'spring':'cherry blossom','summer':'sun with face','autumn':'maple leaf','fall':'maple leaf','winter':'snowflake','weather':'sun behind cloud','hot':'hot face','cold':'cold face',
 'happy':'grinning face','glad':'grinning face with smiling eyes','sad':'crying face','angry':'pouting face','afraid':'fearful face','tired':'tired face','sick':'face with thermometer',
 'ill':'face with thermometer','smile':'slightly smiling face','laugh':'face with tears of joy','cry':'loudly crying face','love':'red heart','kiss':'kiss mark',
 'eat':'fork and knife with plate','drink':'cup with straw','sleep':'sleeping face','read':'open book','write':'writing hand','run':'person running','walk':'person walking',
 'swim':'person swimming','sing':'microphone','dance':'woman dancing','study':'books','learn':'books','work':'briefcase','buy':'shopping cart','sell':'money with wings',
 'listen':'ear','look':'eyes','see':'eyes','watch tv':'television','think':'thinking face','cook ':'cooking','travel':'luggage','fly':'airplane',
 'drive':'automobile','rest':'zzz','wash':'soap','shower':'shower','bath':'bathtub','clean':'broom','open':'door','play':'video game','win':'trophy','prize':'trophy',
 'medicine':'pill','injection':'syringe','computer game':'video game','internet':'globe with meridians','email':'e-mail','e-mail':'e-mail','light':'light bulb','lamp':'light bulb',
 'electricity':'high voltage','gun':'water pistol','knife':'kitchen knife','chopsticks':'chopsticks','bowl':'bowl with spoon','spoon':'spoon','plate':'fork and knife with plate',
 'birthday':'birthday cake','party':'party popper','christmas':'christmas tree','new year':'fireworks','festival':'red paper lantern','lantern':'red paper lantern','red':'red circle',
 'blue':'blue circle','green':'green circle','yellow':'yellow circle','black':'black circle','white':'white circle','orange':'orange circle','purple':'purple circle','brown':'brown circle',
 'number':'input numbers','name':'name badge','question':'red question mark','idea':'light bulb','dream':'thought balloon','word':'speech balloon','language':'speech balloon',
 'chinese character':'ideograph advantage','character':'ideograph advantage','exam':'memo','test':'memo','homework':'memo','class':'school','lesson':'books','sport':'soccer ball',
 'sports':'soccer ball','race':'chequered flag','north':'compass','south':'compass','east':'compass','west':'compass','left':'left arrow','right':'right arrow',
 'up':'up arrow','down':'down arrow','top':'top arrow','big':'elephant','small':'mouse','new':'new button','free':'free button','ok':'ok button',
}
NUM = {'zero':'keycap: 0','one':'keycap: 1','two':'keycap: 2','three':'keycap: 3','four':'keycap: 4','five':'keycap: 5','six':'keycap: 6','seven':'keycap: 7','eight':'keycap: 8','nine':'keycap: 9','ten':'keycap: 10'}
SKIP_POS = {'u','y','c','p','d','e','o','q','m'}  # trợ từ, ngữ khí, liên từ, giới từ, phó từ, thán từ, tượng thanh, lượng từ, số (số xử lý riêng)
def senses(m):
    out=[]
    for s in re.split(r';', m):
        s=re.sub(r'\(.*?\)','',s).strip().lower()
        s=re.sub(r'^to ','',s).strip()
        s=re.sub(r'^(a|an|the) ','',s).strip()
        if s: out.append(s)
    return out
# Các cặp đã soát tay và thấy sai nghĩa (vd. 对 "đúng" ≠ mũi tên phải).
BLOCK = {'权利','新生','学会','闸','玻璃','长','不错','拉','掉','倒','选','中心','轻','练','训练','停车','派','表演','观察','观看','收看','经营','显得','结合','土','公开','开放','游','连','双','对','等','叫','字','班','关','分','动','回来','回去','打','会','能','行','让','种','要','还','只','正','向','点','方','面','度','重','加','经','发','场','表','起','出','过','打开','开','门'}
res={}; stats=collections.Counter()
for f in sorted(glob.glob(os.path.join(os.path.dirname(__file__), '../../../app/src/main/assets/data/hsk*.json'))):
    d=json.load(open(f))
    for w in d['words']:
        pos=set(w.get('pos') or [])
        if w['h'] in BLOCK: continue
        ss=senses(w.get('m',''))
        if not ss: continue
        hit=None
        first=ss[0]
        if first in NUM and len(w['h'])==1: hit=ann.get(NUM[first])
        elif pos and pos <= SKIP_POS: hit=None
        else:
            AMBIG = {'bear','fall','light','rock','open','fire','party','gift','pick','train','free','link','class','work','rest','race',
                     'plane','bank','spring','earth','head','number','time','watch','ring','tie','seal','school','circle','place','body',
                     'person','object','mind','name','hot','cold','happy','sad','look','see','play','drive','sell','clean','wash','write',
                     'read','question','test','dream','idea','word','language','child','children','heart','door','home','city','house'}
            lvl = d['level']
            cands = ss[:2] if lvl <= 3 else ss[:1]
            for s in cands:
                if lvl >= 4 and ('n' not in pos or s in AMBIG):
                    continue
                key=SYN.get(s, s)
                concrete = group.get(ann.get(key)) in {'animals-nature','food-drink','objects','travel-places','flags','activities'}
                if key in ann and (s in SYN or (concrete and pos & {'n','ns','nr','v','a'})):
                    # Khớp đúng tên hình (không khớp theo thẻ phụ, tránh ghép sai nghĩa).
                    hit=ann[key]; break
        if hit:
            res[w['id']]={'h':w['h'],'hex':hit,'en':first}
            stats[d['level']]+=1
json.dump(res,open('matches.json','w'),ensure_ascii=False,indent=0)
print(len(res), dict(stats))


# Chuyển sang WebP 256px vào app/src/main/assets/vocab và ghi assets/data/vocab-images.json (mã từ -> tên ảnh).
if __name__ == '__main__' and os.environ.get('WRITE_ASSETS'):
    import io, cairosvg
    from PIL import Image
    app = os.path.join(os.path.dirname(__file__), '../../../app/src/main/assets')
    os.makedirs(f'{app}/vocab', exist_ok=True)
    for h in sorted({v['hex'] for v in res.values()}):
        png = cairosvg.svg2png(url=f'{OM}/color/svg/{h}.svg', output_width=256, output_height=256)
        Image.open(io.BytesIO(png)).convert('RGBA').save(f'{app}/vocab/{h.lower()}.webp', 'WEBP', quality=82, method=6)
    json.dump({k: v['hex'].lower() for k, v in sorted(res.items())}, open(f'{app}/data/vocab-images.json', 'w'), separators=(',', ':'))
