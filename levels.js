// Every level is data: a world, how much the game balances for you (help 1..0), a target time and a list of track pieces.
// Pieces: flat n | hill height,len | to rise,len | drop height | step height | logs n,gap | mud len,logs | water len,depth | rocks len | whoops n,height
//         jump height | ramp | gap kicker,width | bridge | crumble width | seesaw | lift width | stones n,gap | loose kind,n | '/' is a checkpoint flag
// Special (parts.js): ice len,rise | sand len,height | boost | leap width | spring height | fan width,pulse | wind len,force | tunnel len | hammer n | drum n | elevator height
// Extras: chase (px/s of the thing behind you), night 0..1, rain, boss (last level of a world)
window.LEVELS = [
  // forest: first steps
  { n: 'أول كبسة', w: 0, help: 1.0, t: 19, p: 'flat 10|hill 46 34|hill 64 32/logs 2 16|to 90 30|jump 46/water 34 34|hill 60 30/whoops 3 7|flat 10' },
  { n: 'طلعة ونزلة', w: 0, help: 0.99, t: 17, p: 'hill 40 36|hill 70 36/to 110 32|flat 10|to -110 34/whoops 2 7|hill 90 38/to 60 24|jump 40|flat 8' },
  { n: 'جذوع', w: 0, help: 0.98, t: 22, p: 'logs 2 18|hill 50 30/logs 3 16|to 60 26/logs 4 14/hill 70 30|logs 3 12|flat 8' },
  { n: 'وحل وضحك', w: 0, help: 0.97, t: 20, p: 'flat 8|mud 34 0|hill 60 30/jump 58|logs 2 12|mud 44 1/to 130 34|loose tyre 6/to -150 36|water 40 44|hill 70 30' },
  { n: 'غطسة', w: 0, help: 0.96, t: 19, p: 'water 30 30|hill 50 30/water 40 38/to 120 32|flat 8|drop 70|flat 12/water 46 44|hill 60 30/water 34 48' },
  { n: 'طيران خفيف', w: 0, help: 0.94, t: 21, p: 'jump 44/hill 60 30|jump 60/ramp/to 90 28|jump 72|flat 10/ramp|jump 66' },
  { n: 'موج التراب', w: 0, help: 0.93, t: 21, p: 'whoops 3 8/whoops 5 7|hill 60 30/whoops 3 11|mud 30 0/whoops 6 8|flat 8/whoops 4 12' },
  { n: 'الجسر', w: 0, help: 0.92, t: 24, p: 'logs 3 12/to 120 30|rocks 30/bridge/ramp|whoops 3 9/mud 46 1|to 150 36/jump 74|water 36 44' },
  { n: 'الغابة العميقة', w: 0, help: 0.91, t: 29, rain: 1, p: 'mud 40 1|logs 3 12/water 42 46|to 130 32/mud 52 2|jump 70/bridge/logs 5 11|mud 44 1' },
  { n: 'حارس الغابة', w: 0, help: 0.9, t: 32, boss: 1, p: 'to 160 34|logs 3 11/ramp|water 40 46/whoops 5 10|jump 84/mud 56 3|to 90 26/bridge|jump 90|flat 10' },
  // autumn: steps and balance
  { n: 'الدرج', w: 1, help: 0.88, t: 25, p: 'step 14|flat 8|step 18|flat 10/logs 3 9|step 22|flat 8/jump 70|rocks 34/to 170 36|step 22|flat 12/drop 70|flat 12|mud 40 2/gap 40 150|hill 60 28' },
  { n: 'حصى', w: 1, help: 0.87, t: 18, p: 'rocks 26|hill 50 28/rocks 34|step 12|flat 10/to 110 32|rocks 30/rocks 40|jump 60' },
  { n: 'أول هوة', w: 1, help: 0.85, t: 20, p: 'gap 38 120/flat 8|gap 40 140/hill 70 30|gap 42 150/step 14|flat 8|gap 42 165' },
  { n: 'كومة دواليب', w: 1, help: 0.84, t: 16, p: 'loose tyre 6/hill 60 30|loose crate 6/jump 58|loose tyre 6|to 80 28/loose crate 6|loose tyre 6' },
  { n: 'الميزان', w: 1, help: 0.83, t: 29, p: 'hill 60 28/seesaw/gap 44 170/rocks 34|seesaw/to 190 38|loose crate 6/to -200 40|water 40 50/whoops 4 11|gap 46 190|flat 10' },
  { n: 'ميزانين', w: 1, help: 0.81, t: 21, p: 'seesaw/seesaw|flat 16|hill 60 28/logs 3 11|seesaw/seesaw|flat 12|seesaw|flat 10' },
  { n: 'طلوع النفس', w: 1, help: 0.8, t: 15, p: 'to 180 40|flat 8/step 16|flat 8|to 150 34/to 210 42|rocks 24/drop 120|flat 14|to 130 30|drop 80|flat 12' },
  { n: 'خشب عتيق', w: 1, help: 0.79, t: 19, p: 'crumble 220/hill 50 28|crumble 260/bridge/crumble 300|step 16|flat 10/bridge|flat 10|crumble 280' },
  { n: 'لا توقف', w: 1, help: 0.77, t: 29, p: 'flat 6|crumble 260/step 22|flat 8/gap 48 200/logs 4 8|mud 44 2/crumble 360/to 160 32|jump 86/crumble 300|hill 80 28' },
  { n: 'حارس الخريف', w: 1, help: 0.76, t: 33, boss: 1, p: 'step 20|flat 8|step 20|flat 10/seesaw|flat 14|gap 46 190/crumble 340|rocks 30/gap 46 180|gap 48 200/loose crate 6|to 190 34|seesaw' },
  // beach: springs and sand
  { n: 'عالرمل', w: 4, help: 0.76, t: 15, p: 'sand 30 4|hill 40 28/sand 44 6/water 34 34|sand 30 5/sand 56 7|flat 8' },
  { n: 'نطّة', w: 4, help: 0.75, t: 18, p: 'spring 90/hill 50 28|spring 120/drop 90|flat 12|spring 130|drop 60|flat 12/spring 150' },
  { n: 'درج النوابض', w: 4, help: 0.74, t: 22, p: 'spring 100|spring 100/drop 120|flat 14|spring 140/spring 110|spring 110|spring 110|drop 140|flat 16' },
  { n: 'المد والجزر', w: 4, help: 0.73, t: 20, p: 'water 50 46/sand 36 7|water 44 50/stones 3 24/water 56 54|spring 110|flat 10' },
  { n: 'بيوت الرمل', w: 4, help: 0.72, t: 24, p: 'sand 40 11|sand 40 13/loose crate 6|sand 34 8/sand 60 12|jump 64/spring 130|loose crate 6|flat 8' },
  { n: 'صخور الميناء', w: 4, help: 0.7, t: 19, p: 'stones 4 26/rocks 36|spring 140/stones 5 30|sand 34 7/spring 120|flat 6|stones 4 32' },
  { n: 'دلافين', w: 4, help: 0.69, t: 30, p: 'jump 70|water 40 48/ramp|water 44 50/gap 44 170|water 38 52/spring 160|drop 100|flat 14/jump 88|water 50 54' },
  { n: 'رصيف مكسّر', w: 4, help: 0.68, t: 19, p: 'crumble 260|sand 34 7/crumble 320|spring 130/stones 4 30|crumble 300/bridge|sand 40 9' },
  { n: 'شتوة صيف', w: 4, help: 0.67, t: 25, rain: 1, p: 'sand 50 9|logs 4 10/spring 170|drop 100|flat 14/water 52 56|step 20|flat 8/gap 46 200|sand 44 10' },
  { n: 'حارس الشط', w: 4, help: 0.66, t: 30, boss: 1, p: 'spring 150|spring 150/stones 6 32|sand 40 10/crumble 340|spring 170/drop 150|flat 14|water 54 56/gap 48 210|spring 180' },
  // desert: speed
  { n: 'دعسة بنزين', w: 5, help: 0.66, t: 12, p: 'boost|hill 60 30/boost|jump 60|flat 10/sand 40 7|boost|hill 80 34/boost|whoops 3 8|flat 8' },
  { n: 'قفزة الوادي', w: 5, help: 0.65, t: 19, p: 'leap 280/sand 36 7|leap 300/hill 60 28|leap 320/leap 330|flat 8' },
  { n: 'كثبان', w: 5, help: 0.64, t: 29, p: 'sand 60 14/sand 50 18|to 120 32/sand 70 16|jump 70/drop 100|flat 12|sand 60 20' },
  { n: 'العاصفة', w: 5, help: 0.63, t: 17, chase: 215, p: 'flat 12|sand 40 8/hill 60 30|logs 2 14/boost|hill 80 34|sand 30 6/jump 60|whoops 3 8/boost|sand 40 7|hill 50 28' },
  { n: 'الميناء الجاف', w: 5, help: 0.62, t: 24, p: 'rocks 40|boost|jump 80/loose crate 6|leap 310/rocks 44|sand 44 10/boost|to 200 34|drop 100|flat 14' },
  { n: 'سراب', w: 5, help: 0.6, t: 22, p: 'wind 40 4|sand 34 8/wind 50 5|jump 62/spring 140|wind 44 5/leap 320|wind 48 6' },
  { n: 'قافلة', w: 5, help: 0.59, t: 19, p: 'logs 5 9|sand 40 9/drum 2|flat 8/drum 3|sand 40 10/boost|jump 90|drum 3|flat 8' },
  { n: 'سلسلة قفز', w: 5, help: 0.58, t: 24, p: 'leap 300|leap 320/gap 46 200|leap 330/leap 340|gap 48 210/leap 350|flat 10|jump 84' },
  { n: 'ليل البدو', w: 5, help: 0.57, t: 24, night: 0.85, p: 'sand 50 11|rocks 34/seesaw|flat 14|leap 330/crumble 340|sand 44 12/spring 170|leap 340' },
  { n: 'حارس الصحرا', w: 5, help: 0.56, t: 23, chase: 240, boss: 1, p: 'boost|sand 44 9|logs 3 11/leap 330|hill 70 28/sand 40 9|jump 84|boost|whoops 3 9/leap 350|sand 36 9/boost|to 160 34|drop 80|flat 14' },
  // sunset: machines
  { n: 'المصعد', w: 2, help: 0.56, t: 38, p: 'whoops 3 11/lift 330/rocks 36|step 24|flat 8/gap 50 210/seesaw/lift 420/to 200 36|drop 90|flat 12|jump 84' },
  { n: 'الريح', w: 2, help: 0.55, t: 23, p: 'wind 50 7|hill 60 28/wind 60 8|logs 3 11/gap 46 200|wind 50 8/wind 60 9|step 22|flat 8' },
  { n: 'بكرات', w: 2, help: 0.54, t: 33, p: 'drum 3|flat 8/drum 4|step 20|flat 8/rocks 34|drum 4/seesaw|flat 14|drum 5|flat 8/gap 48 205|drum 4/spring 160|drum 6|flat 8' },
  { n: 'أول شاكوش', w: 2, help: 0.53, t: 27, p: 'hammer 1/hill 60 28|hammer 1/hammer 2|jump 74/logs 3 10|hammer 2' },
  { n: 'حجارة النهر', w: 2, help: 0.52, t: 32, p: 'hill 70 26/stones 4 34/step 26|flat 8|step 26|flat 10/stones 6 38/gap 52 230/mud 48 2|to 210 36/crumble 360/stones 5 42' },
  { n: 'معمل الخشب', w: 2, help: 0.52, t: 39, p: 'drum 4|hammer 1/crumble 360|drum 3/lift 380|hammer 2/hammer 1|drum 5|flat 8/lift 400|crumble 320' },
  { n: 'طيارة ورق', w: 2, help: 0.51, t: 26, p: 'wind 50 8|spring 170/gap 48 215|wind 50 9/leap 340|wind 60 9/spring 190|drop 110|flat 14|wind 60 10' },
  { n: 'عالوقت', w: 2, help: 0.5, t: 73, p: 'hammer 2|lift 390/lift 420|hammer 2/seesaw|flat 16|hammer 3/lift 430|flat 8|lift 400' },
  { n: 'راس الجبل', w: 2, help: 0.49, t: 32, p: 'to 180 32|step 24|flat 8/to 190 32|rocks 34/seesaw/gap 54 240/to 200 32|loose tyre 6/lift 420/drop 110|flat 14|jump 96/water 40 54' },
  { n: 'حارس الغروب', w: 2, help: 0.48, t: 61, boss: 1, p: 'hammer 3|drum 4/lift 440|wind 56 10/gap 52 230|hammer 2|drum 5/stones 5 36|lift 420/leap 360/hammer 3' },
  // swamp: heavy mud
  { n: 'بحر الوحل', w: 6, help: 0.48, t: 30, p: 'mud 60 2|hill 60 28/mud 70 3|logs 3 9/mud 50 1|mud 60 3/step 22|flat 8|mud 80 4' },
  { n: 'خشب ملزّق', w: 6, help: 0.47, t: 35, p: 'drum 5|mud 40 2/logs 6 8|water 46 52/drum 6|stones 4 34/mud 56 3|drum 5|flat 8' },
  { n: 'جسر المستنقع', w: 6, help: 0.47, t: 32, p: 'bridge|mud 44 2/bridge|flat 10|bridge/stones 5 34|bridge/bridge|crumble 340|flat 8/gap 50 215|bridge/mud 50 2|crumble 360|bridge' },
  { n: 'ضفادع', w: 6, help: 0.46, t: 27, p: 'spring 150|mud 40 2/stones 4 36|spring 170/spring 160|stones 5 36/spring 180|spring 160|drop 160|flat 16' },
  { n: 'غرقان', w: 6, help: 0.45, t: 31, p: 'water 60 60|mud 44 2/water 50 62|step 24|flat 8/water 64 60|logs 4 8/mud 60 3|water 60 64' },
  { n: 'الضباب', w: 6, help: 0.45, t: 28, night: 0.6, p: 'rocks 44|mud 48 3/gap 50 215|stones 5 36/seesaw|flat 14|mud 56 3/stones 6 36|rocks 40' },
  { n: 'طوفان', w: 6, help: 0.44, t: 24, chase: 205, p: 'logs 3 11|hill 60 28/mud 34 1|jump 74/whoops 4 10|logs 3 10/water 34 40|to 120 30/jump 80|mud 34 1|hill 60 28' },
  { n: 'غليان', w: 6, help: 0.43, t: 37, p: 'fan 260/fan 300|mud 44 2/spring 160|fan 300/fan 340|stones 4 34/mud 60 3|fan 380/stones 5 36|spring 180|fan 320' },
  { n: 'تماسيح', w: 6, help: 0.43, t: 21, p: 'stones 7 36|flat 8/crumble 420|stones 5 38/hammer 2|stones 6 38/drum 6|crumble 380|flat 8' },
  { n: 'حارس المستنقع', w: 6, help: 0.42, t: 43, boss: 1, p: 'mud 70 4|step 26|flat 8/fan 360|stones 6 38/drum 6|hammer 2|mud 50 3/bridge|spring 190/water 60 62|logs 5 7|gap 52 235' },
  // snow: ice
  { n: 'تزحلق', w: 3, help: 0.42, t: 27, p: 'ice 30 0|hill 60 30/ice 40 -60|flat 8/ice 34 0|logs 2 12/ice 50 -90|flat 8|jump 70/ice 40 40|ice 40 -80/ice 34 0|gap 50 215|ice 30 -50' },
  { n: 'طلعة جليد', w: 3, help: 0.41, t: 29, p: 'ice 34 50|flat 8/ice 40 70|ice 30 -50/step 22|flat 8|ice 44 80/ice 44 90|drop 110|flat 14/ice 40 80|step 24|flat 8|ice 40 80/stones 5 36|ice 44 100' },
  { n: 'التلج', w: 3, help: 0.4, t: 36, p: 'whoops 4 13/gap 54 250/step 28|flat 8|step 28|flat 10/stones 6 42/crumble 420/seesaw/to 220 34|drop 100|flat 12/gap 56 260' },
  { n: 'الانهيار', w: 3, help: 0.4, t: 28, chase: 225, p: 'ice 26 -40|hill 60 30/logs 3 11|jump 76/ice 30 -60|whoops 3 9/boost|hill 80 32|ice 24 0/jump 84|ice 40 -90|hill 60 28/logs 3 10|ice 34 -50|boost/hill 80 30|whoops 4 10|jump 90' },
  { n: 'جليد عالنهر', w: 3, help: 0.39, t: 32, p: 'ice 30 0|stones 5 38/ice 34 -40|gap 52 220/stones 6 38|ice 40 60/ice 30 0|water 50 56|ice 30 0/bridge|ice 36 -50/gap 52 230|ice 30 0|stones 6 38' },
  { n: 'ريح القطب', w: 3, help: 0.38, t: 26, p: 'wind 60 11|ice 34 0/ice 40 -60|wind 60 11/spring 180|wind 60 12/wind 70 12|ice 44 70' },
  { n: 'خبير', w: 3, help: 0.37, t: 52, p: 'logs 5 7|step 28|flat 8/lift 440/gap 56 260/stones 6 34/to 220 32|step 28|flat 8/seesaw/crumble 460/whoops 5 14|gap 58 270/mud 44 2' },
  { n: 'تزلج ليلي', w: 3, help: 0.37, t: 32, night: 0.85, p: 'ice 50 -110|jump 90/ice 40 -70|leap 350/ice 36 0|seesaw|flat 14/ice 60 -140|gap 54 240/rocks 40|ice 44 -90/leap 360|ice 40 0|crumble 400' },
  { n: 'معمل التلج', w: 3, help: 0.36, t: 44, p: 'ice 30 0|hammer 2/drum 5|ice 36 60/lift 440|ice 30 -40|hammer 2/ice 30 0|drum 5|elevator 160' },
  { n: 'حارس التلج', w: 3, help: 0.35, t: 62, boss: 1, p: 'step 28|flat 8|step 28|flat 8/gap 58 270/stones 7 36/lift 460/seesaw/to 240 32|rocks 38/crumble 500/drop 120|flat 12|jump 104/gap 60 285/mud 48 2|flat 14|step 24|flat 10' },
  // mine: low roofs, elevators
  { n: 'النفق', w: 7, help: 0.35, t: 39, p: 'tunnel 44/logs 2 14|tunnel 56/tunnel 70|step 20|flat 8/rocks 30|tunnel 80/gap 50 220|tunnel 60/logs 4 9|tunnel 70|step 24|flat 8' },
  { n: 'مصعد الفحم', w: 7, help: 0.34, t: 50, p: 'elevator 140/tunnel 48|elevator 170/elevator 190|drop 120|flat 14|tunnel 50/elevator 200|elevator 150' },
  { n: 'عربة هاربة', w: 7, help: 0.33, t: 28, chase: 225, p: 'boost|tunnel 56/tunnel 40|boost|hill 70 30/logs 3 11|tunnel 50|boost/jump 76|tunnel 60|flat 8/hill 80 30|boost|tunnel 50/rocks 30|jump 84|tunnel 44' },
  { n: 'كهف الكريستال', w: 7, help: 0.33, t: 29, p: 'gap 52 230|tunnel 50/spring 190|tunnel 56/stones 6 38|elevator 180/crumble 420|tunnel 60|spring 170' },
  { n: 'كسّارة', w: 7, help: 0.32, t: 55, p: 'hammer 3|tunnel 50/drum 6|hammer 2/tunnel 60|hammer 3/elevator 200|hammer 2|drum 5|flat 8' },
  { n: 'بير عميق', w: 7, help: 0.31, t: 57, p: 'elevator 240|drop 160|flat 16/fan 360|elevator 180/lift 440|elevator 220/fan 400|tunnel 56' },
  { n: 'سكة مقطوعة', w: 7, help: 0.3, t: 25, p: 'tunnel 50|gap 52 235/tunnel 44|crumble 440/tunnel 50|leap 360/bridge|tunnel 60|gap 54 245' },
  { n: 'عتمة', w: 7, help: 0.3, t: 29, night: 0.95, p: 'rocks 44|tunnel 60/seesaw|flat 14|gap 54 240/stones 7 38|tunnel 50/hammer 3|crumble 440' },
  { n: 'ديناميت', w: 7, help: 0.29, t: 46, p: 'spring 200|loose crate 6|tunnel 50/logs 5 8|spring 180/hammer 2|leap 370/loose crate 6|flat 10|elevator 220/bridge|loose tyre 6|flat 10' },
  { n: 'حارس المنجم', w: 7, help: 0.28, t: 59, boss: 1, p: 'tunnel 64|elevator 230/hammer 3|drum 6/fan 420|tunnel 60/lift 450|elevator 200|spring 190/crumble 460|tunnel 56|gap 56 250' },
  // volcano: lava
  { n: 'أول حمم', w: 8, help: 0.28, t: 20, p: 'stones 5 38/gap 54 240|stones 6 38/hill 80 28|stones 7 38/stones 5 42|step 26|flat 8' },
  { n: 'أرض عم تنهار', w: 8, help: 0.27, t: 35, p: 'crumble 460/crumble 400|crumble 380/step 28|flat 8|crumble 480/crumble 440|gap 56 250/seesaw|flat 14|crumble 500/gap 56 250|crumble 460|stones 5 40' },
  { n: 'مدخنة', w: 8, help: 0.26, t: 27, p: 'fan 380 1|flat 8/fan 420|stones 6 38/spring 200|fan 400 1/fan 460 1|crumble 420' },
  { n: 'سباق الحمم', w: 8, help: 0.25, t: 31, chase: 245, p: 'boost|jump 84|logs 2 12/hill 80 30|whoops 4 11/leap 340|hill 60 28/jump 90|boost|rocks 30/logs 3 11|leap 350|flat 8/boost|hill 80 30|jump 90/whoops 4 11|leap 360|flat 10' },
  { n: 'مطرقة النار', w: 8, help: 0.24, t: 45, p: 'hammer 2/hammer 2|crumble 440/hammer 1|stones 7 40/hammer 3/leap 370/hammer 2|stones 5 40/hammer 1|gap 54 240' },
  { n: 'رماد', w: 8, help: 0.24, t: 25, night: 0.6, p: 'sand 50 12|gap 56 250/wind 60 13|stones 6 40/sand 60 16|spring 210/wind 70 13|gap 56 255' },
  { n: 'معمل الحديد', w: 8, help: 0.23, t: 99, p: 'drum 6|elevator 220/lift 450|drum 6/elevator 240|hammer 3|lift 440/drum 7|hammer 3|elevator 200' },
  { n: 'فوهة البركان', w: 8, help: 0.22, t: 36, p: 'to 240 32|fan 440 1/spring 220|spring 210/elevator 260|stones 7 40/fan 480 1|to 220 30|gap 58 260' },
  { n: 'حجر فوق حجر', w: 8, help: 0.21, t: 24, p: 'stones 8 40|flat 8/seesaw|flat 14|stones 7 42/stones 6 44|crumble 480/leap 380|stones 8 40' },
  { n: 'حارس البركان', w: 8, help: 0.2, t: 72, boss: 1, p: 'hammer 3|stones 7 42/fan 480 1|elevator 240/crumble 500/hammer 2/spring 220|lift 460/gap 58 265|drum 6|stones 6 44' },
  // moon: low gravity
  { n: 'خطوة صغيرة', w: 9, help: 0.2, t: 18, p: 'jump 90|hill 80 34/gap 50 330/jump 100|rocks 40/gap 54 380|hill 100 34' },
  { n: 'قفزة كبيرة', w: 9, help: 0.19, t: 28, p: 'leap 480|whoops 3 10/ice 40 0|leap 520/gap 56 400|seesaw|flat 14/ramp|leap 540/leap 560|jump 100|flat 12' },
  { n: 'نوابض القمر', w: 9, help: 0.18, t: 70, p: 'spring 260|flat 6|spring 240/crumble 460|spring 280/rocks 40|spring 260|gap 56 400/lift 440|spring 300/drum 5|spring 240|flat 10' },
  { n: 'مركبة', w: 9, help: 0.17, t: 86, p: 'lift 470|fan 480/elevator 260|lift 460/fan 520 1|elevator 280/lift 480/hammer 2|fan 500 1' },
  { n: 'ثقب أسود', w: 9, help: 0.16, t: 26, chase: 262, p: 'boost|jump 96|hill 80 32/leap 500|whoops 4 12/logs 4 9|jump 104|boost/leap 520|hill 90 30/jump 100|boost|rocks 40' },
  { n: 'الجهة المظلمة', w: 9, help: 0.16, t: 30, night: 0.95, p: 'stones 7 44|gap 58 400/crumble 500|spring 280/tunnel 60|stones 8 44/seesaw|flat 14|leap 540' },
  { n: 'حزام الكويكبات', w: 9, help: 0.15, t: 43, p: 'loose crate 6|rocks 60/hammer 2|gap 58 410/rocks 50|drum 7|flat 8/hammer 3/loose tyre 6|rocks 50|jump 100' },
  { n: 'محطة الفضا', w: 9, help: 0.14, t: 76, p: 'elevator 280|tunnel 60/fan 540 1/hammer 3/drum 7|elevator 260/tunnel 70|lift 480|elevator 260' },
  { n: 'قبل الأخير', w: 9, help: 0.13, t: 60, p: 'step 30|flat 8|step 30|flat 8|gap 58 410/stones 8 44|fan 540 1/hammer 2|crumble 520/hammer 2/ice 40 100/leap 540/seesaw|flat 14/hammer 2/spring 300|flat 8' },
  { n: 'وحش القمر', w: 9, help: 0.12, t: 104, boss: 1, p: 'leap 560/hammer 2/elevator 280|stones 8 44/fan 560 1|drum 7/tunnel 64/crumble 540|spring 300/lift 490/hammer 2/gap 60 430|seesaw|flat 14/ice 44 110|spring 280|leap 580|flat 10' }].map(l => ({ ...l, p: l.p.replace(/\//g, '|cp|') }));
// Mountain trails («طلعات الجرد»): they climb all the way. can: the bikes that get up, by number; the ground decides it, and `ride.mjs trails` and `Check trails` prove it.
// up: which part of the mountain it is, 0 the valley, 1 the highest summit: trees, clouds, snow and sky follow it. c: coins for the first time at the top.
// Pieces for these: rise degrees,len,ground[,log or rock,count] | ledges n,height,degrees,ground | chasm width,lip,up | crack width,up | gate height | rope
window.TRAILS = [
  { n: 'درب الزعتر', w: 10, help: .9, c: 20, can: '012345678', up: [0, .26], p: 'flat 6|rise 13 60 grass|flat 10|rise 18 80/flat 6|logs 2 14|rise 20 90 grass|flat 14/to -70 30|flat 6|rise 23 110|coins 5|flat 10/ledges 2 10 6|flat 10|rise 22 110 grass/rise -16 40|flat 8|whoops 2 6|rise 25 120|flat 12/rise 21 80 rock|flat 8|hill 36 30/rise 24 90 grass log 2|flat 8|rise 27 120 grass' },
  { n: 'طلعة الأرز', w: 10, help: .85, c: 25, can: '012345678', up: [.06, .52], p: 'rise 20 90 grass|flat 10/rise 22 100 grass log 3|flat 12/rope|rise 26 110/flat 8|logs 3 13|rise 24 90 grass log 2/rise -22 50|flat 10|gate|rise 28 120|flat 10/rope|ledges 3 12 10|flat 10/mud 34 1|rise 28 120 grass/water 34 40|rise 26 80 rock|flat 6|coins 4/rise 24 70 grass log 3|flat 6|rise 30 120 rock' },
  { n: 'ضهر الجمل', w: 11, help: .8, c: 30, can: '012345678', up: [.18, .5], p: 'rise 26 90|flat 5|rise -20 40|flat 8/rise 30 100|flat 6|rise -24 40|flat 8|rise 22 70 rock/flat 6|chasm 110 26 10|flat 6|chasm 110 26 10|rise 28 100/rise 27 100 scree|flat 6|rise -28 36|flat 12/rise 24 60 rock rock 3|flat 8|rise 32 120/rise -26 50|flat 12|chasm 130 30 -30|flat 14/rise 34 120|flat 6|rise -18 24|rise 30 100 rock/hill 50 26|hill 60 26|rise 33 110' },
  { n: 'الزحليطة', w: 12, help: .72, c: 35, can: '01234568', up: [.04, .52], p: 'rise 20 80 grass|flat 10/rise 17 80 mud|flat 10|rise 24 90 grass log 2/water 34 40|rise 21 70 mud|flat 10/rise -24 40 mud|flat 10|rise 28 110/rise 14 60 mud log 2|flat 10|ledges 3 14 10|rise 26 80 grass/rise 21 80 mud|flat 12/rise -26 40 mud|flat 14|gate|rise 30 110 grass/rise 26 100|rise 18 60 mud|flat 8/bridge|rise 31 120 rock' },
  { n: 'درج الجن', w: 11, help: .66, c: 40, can: '0134567', up: [.25, .6], p: 'ledges 4 14 12|flat 8|rise 28 90 rock/ledges 5 18 10|flat 10|rise 34 90 rock/slope 35 120 rock|crack 224 50|flat 8/rise -30 40 rock|flat 10|ledges 4 20 14|flat 8/rise 30 70 rock rock 4|flat 10|ledges 3 24 6|flat 10|rise 38 90 rock/rise 43 110 rock|flat 12/chasm 150 34 20|ledges 6 16 18|flat 8/slope 35 120 rock|crack 224 50|flat 8|ledges 4 22 10|flat 6|rise 40 90 rock' },
  { n: 'خرم الإبرة', w: 14, help: .6, c: 50, can: '013456', up: [.3, .65], p: 'rise 28 90 rock|flat 26|gate 132/rise 29 100 sand|flat 14|gate 132|flat 10|gate 132/rise -32 50 scree|flat 14|gate 130|rise 32 110/slope 35 120|crack 224 50|flat 10/whoops 1 9|flat 6|gate 134|rise 24 70 rock rock 3|rise 34 80/ledges 4 18 14|flat 12|gate 132|rise 36 90 rock/rise 29 100 sand|flat 10|rise 38 100 rock/rise -34 44|flat 14|gate 130|rise 36 120 rock/ledges 3 20 8|flat 12|gate 130|flat 10|gate 132|rise 40 110 rock' },
  { n: 'حفّة الغيم', w: 13, help: .54, c: 60, can: '013456', up: [.42, .8], p: 'rise 30 100 snow|flat 10/chasm 150 32 10|flat 8|chasm 150 32 10|rise 30 90/rope|flat 6|wind 50 6|rise 34 100 snow/rise 22 80 mud|flat 10|chasm 180 38 0|flat 8|chasm 160 34 0/slope 35 130|crack 224 50|flat 10|rise 36 90 snow/rise -34 50 snow|flat 14|chasm 200 40 -20|flat 8/rope|rope|rise 38 110 snow/rise 24 60|wind 60 8|chasm 190 40 0|rise 40 110 rock/slope 35 130|crack 224 50|flat 8|rise 32 100 snow' },
  { n: 'رمل السما', w: 14, help: .48, c: 70, can: '034568', up: [.35, .7], p: 'sand 50 12|rise 22 90 sand/rise 26 100 sand|flat 8|rise -28 40 sand|flat 8|rise 28 80 sand/rise 33 100 sand|flat 12/chasm 180 38 0|sand 40 14|rise 38 100/wind 60 9|rise 28 100 sand rock 2/rise -36 50 sand|flat 12|rise 33 100 sand|flat 10/ledges 4 20 12|flat 10|rise 24 80 sand|rise 42 100 rock|flat 8/chasm 200 40 -40|sand 36 16|flat 6|chasm 200 40 0|rise 36 90/rise 31 120 sand|flat 8|rise 36 90 rock' },
  { n: 'البحص الهربان', w: 11, help: .42, c: 80, can: '034568', up: [.45, .78], p: 'rise 30 90 scree|flat 10/rise 34 90 scree rock 2|flat 10/rise -36 60 scree|flat 12|chasm 170 36 0|flat 8|rise 33 80/rise 39 110 scree|flat 12/rocks 40|rise 36 100 scree/ledges 4 22 12 scree|flat 8|rise 42 100 rock/rise -38 60 scree|flat 14|gate 132|flat 8|rise 36 80 scree/rise 39 110 scree|flat 10|rise 30 70 rock rock 4/rope|rise 34 100 scree rock 3|flat 8|chasm 190 40 0/rise 38 120 scree|flat 6|rise 40 90 rock' },
  { n: 'شير النسر', w: 13, help: .36, c: 100, can: '3456', up: [.5, .88], p: 'rise 38 100 rock|flat 14|chasm 180 38 10/rise 36 110 snow|flat 8|ledges 4 24 12/slope 33 160 scree|crack 336 20|flat 8/rise -40 50 rock|flat 14|chasm 220 42 0|flat 10|rise 36 90 snow/rise 45 110 rock|flat 10/rope|flat 10|chasm 180 38 0|flat 28|gate 132|rise 34 90 snow/rise 27 90 mud|flat 10|rise 42 110 rock/slope 33 160 scree|crack 308 20|flat 10/ledges 4 20 12|flat 8/rise 40 120 snow' },
  { n: 'نَفَس واحد', w: 14, help: .32, c: 120, can: '3457', up: [.4, .85], p: 'rise 36 140|flat 16|chasm 240 46 0|flat 8/slope 33 200|crack 434 50|flat 10/rise -38 60|flat 20|chasm 260 48 0|flat 10|rise 38 120/rise 44 130|flat 26|gate 134/slope 30 200|crack 462 36|flat 10/ledges 3 22 12|flat 12|rise 44 130|flat 24|chasm 250 48 -30/slope 36 160|crack 308 60|flat 10|rise 44 130' },
  { n: 'سقف الدني', w: 13, help: .28, c: 150, can: '345', up: [.55, 1], p: 'rise 38 120 rock|flat 14|chasm 210 42 0|flat 8/rise 27 100 mud|flat 10|ledges 4 24 14|flat 8/slope 30 220|crack 462 36|flat 10/rise -40 60 snow|flat 14|gate 132|flat 8|chasm 200 40 0|flat 8|rise 40 100 snow/rise 39 120 scree|flat 10|rope/wind 60 10|rise 42 110 rock rock 2|flat 10/rise 32 100 sand|flat 12|chasm 180 38 0|flat 6|chasm 180 38 0|flat 8/slope 33 160 scree|crack 308 20|flat 10|ledges 5 24 14|flat 8/rise -36 50 scree|flat 14|gate 132|rise 38 120 rock/rise 36 90|flat 8|rise 42 140 snow' }].map((l, i) => ({ ...l, p: l.p.replace(/\//g, '|cp|'), trail: i + 1, seed: 40 + i }));
// The order in which the worlds are played, and the stars needed to enter each one
window.TOUR = [0, 1, 4, 5, 2, 6, 3, 7, 8, 9];
window.GATES = [0, 12, 26, 41, 57, 74, 92, 110, 129, 148];
window.WORLDS = [
  { n: 'الغابة', ground: 'grass', sky: ['#2f9fe8', '#97d8f7', '#fff3cc'], fog: [206, 232, 226], far: [[214, 232, 244], [104, 146, 188]], near: [[150, 196, 128], [52, 112, 92]], leaf: [[14, 72, 34], [132, 200, 62]], grass: [[52, 116, 22], [164, 222, 66]], under: '#3f7a30', soil: [[92, 52, 26], [184, 120, 66]], trail: [[150, 98, 54], [222, 166, 104]] },
  { n: 'الخريف', ground: 'grass', sky: ['#4c8fd0', '#f3cf9e', '#ffe6a0'], fog: [246, 214, 164], far: [[236, 196, 170], [150, 106, 122]], near: [[222, 142, 74], [122, 66, 48]], leaf: [[122, 34, 8], [255, 158, 36]], grass: [[128, 84, 16], [240, 186, 58]], under: '#8a5520', soil: [[88, 44, 22], [182, 104, 54]], trail: [[150, 88, 44], [226, 158, 90]] },
  { n: 'الغروب', sky: ['#4a2f9a', '#ee5c80', '#ffbe5c'], fog: [244, 142, 116], far: [[238, 132, 142], [104, 56, 124]], near: [[176, 80, 104], [68, 36, 86]], leaf: [[28, 18, 48], [156, 88, 92]], grass: [[74, 42, 62], [232, 130, 78]], under: '#4c2648', soil: [[72, 32, 38], [170, 84, 64]], trail: [[140, 70, 60], [236, 142, 88]] },
  { n: 'التلج', ground: 'snow', sky: ['#3f8fdc', '#b4dcf6', '#fbf6e8'], fog: [222, 236, 248], far: [[246, 251, 255], [132, 170, 214]], near: [[222, 236, 248], [84, 128, 164]], leaf: [[14, 66, 74], [204, 230, 236]], grass: [[140, 170, 184], [250, 253, 255]], under: '#86a9c2', soil: [[70, 62, 74], [152, 138, 138]], trail: [[202, 216, 234], [255, 255, 255]], snow: 1, grip: .82, wave: [238, 246, 252] },
  { n: 'الشط', tree: 'palm', dense: .42, sky: ['#0f8fd8', '#7fe0ee', '#fff0c0'], fog: [206, 240, 240], far: [[196, 238, 240], [70, 168, 196]], near: [[240, 222, 164], [150, 170, 120]], leaf: [[10, 88, 52], [150, 220, 72]], grass: [[92, 140, 40], [214, 232, 104]], under: '#c9b277', soil: [[150, 104, 58], [232, 190, 120]], trail: [[206, 160, 98], [250, 220, 160]], wave: [250, 222, 160] },
  { n: 'الصحرا', tree: 'cactus', dense: .22, sky: ['#2f8fd6', '#f7c986', '#ffe9b0'], fog: [250, 218, 168], far: [[244, 178, 122], [176, 84, 66]], near: [[238, 176, 98], [178, 92, 50]], leaf: [[24, 84, 50], [146, 196, 92]], grass: [[150, 116, 40], [240, 206, 104]], under: '#b06a34', soil: [[140, 66, 32], [226, 142, 76]], trail: [[206, 136, 70], [252, 206, 130]], wave: [236, 178, 102] },
  { n: 'المستنقع', ground: 'grass', tree: 'dead', dense: .55, rain: 1, sun: .25, grip: .95, sky: ['#3f5a58', '#8aa58c', '#cfd9a8'], fog: [150, 172, 142], far: [[128, 156, 136], [62, 90, 82]], near: [[96, 124, 84], [38, 58, 46]], leaf: [[28, 34, 26], [122, 128, 84]], grass: [[38, 72, 28], [140, 178, 66]], under: '#33472f', soil: [[42, 36, 24], [104, 88, 54]], trail: [[72, 60, 36], [146, 126, 80]], wave: [112, 128, 92] },
  { n: 'المنجم', tree: 'crystal', dense: .3, bare: 1, sun: 0, clouds: 0, sky: ['#120f26', '#2a2150', '#4a3a7a'], fog: [70, 58, 116], far: [[92, 78, 142], [34, 28, 64]], near: [[70, 56, 104], [26, 20, 46]], leaf: [[40, 60, 150], [120, 240, 255]], grass: [[60, 54, 90], [150, 140, 190]], under: '#241c44', soil: [[40, 32, 56], [104, 86, 122]], trail: [[92, 78, 110], [176, 158, 190]], wave: [150, 130, 190] },
  { n: 'البركان', tree: 'dead', dense: .34, bare: 1, lava: 1, sun: .4, clouds: .4, sky: ['#2a0d18', '#a02a1c', '#ff9a3c'], fog: [196, 84, 48], far: [[150, 52, 40], [52, 18, 26]], near: [[96, 34, 30], [30, 12, 18]], leaf: [[16, 10, 12], [92, 50, 42]], grass: [[60, 30, 26], [140, 70, 50]], under: '#3a1218', soil: [[36, 22, 24], [96, 58, 52]], trail: [[70, 46, 46], [150, 104, 94]], wave: [255, 120, 30] },
  { n: 'القمر', tree: 'spire', dense: .3, bare: 1, stars: 1, sun: 0, clouds: 0, grav: 8, sky: ['#03040f', '#0d1336', '#2a2f66'], fog: [70, 78, 130], far: [[150, 156, 190], [56, 60, 96]], near: [[176, 178, 200], [76, 78, 110]], leaf: [[70, 72, 98], [214, 216, 232]], grass: [[120, 122, 146], [220, 222, 236]], under: '#4b4f78', soil: [[72, 74, 96], [156, 158, 180]], trail: [[150, 152, 174], [226, 228, 240]], wave: [130, 90, 220] },
  // the mountains, for the trails only. peak: the sky, the far summits, the clouds and the trees change with the height. deep: rock far under the road, high: sky at the top
  { n: 'وادي الأرز', peak: 1, ground: 'hard', tree: 'cedar', dense: .8, deep: '#4a5058', high: ['#0f4fa8', '#5fa9e6', '#dff0fb'], sky: ['#2b86d8', '#8fcdf2', '#eaf6f4'], fog: [198, 222, 232], far: [[206, 220, 236], [92, 116, 152]], near: [[128, 166, 120], [50, 86, 84]], leaf: [[12, 54, 34], [104, 158, 66]], grass: [[52, 104, 30], [158, 202, 78]], under: '#55744e', soil: [[88, 84, 78], [176, 168, 150]], trail: [[150, 128, 98], [222, 202, 164]] },
  { n: 'الجرد', peak: 1, ground: 'hard', tree: 'cedar', dense: .3, clouds: .6, deep: '#6a5a4c', high: ['#1b4f9c', '#6fb0e0', '#f0ead8'], sky: ['#3a8ad0', '#a9d6ec', '#fbeecb'], fog: [226, 216, 196], far: [[236, 222, 202], [146, 124, 120]], near: [[206, 180, 138], [122, 98, 84]], leaf: [[36, 62, 36], [138, 154, 84]], grass: [[120, 112, 52], [214, 200, 122]], under: '#a08c6a', soil: [[126, 104, 82], [220, 198, 164]], trail: [[176, 148, 110], [244, 224, 184]] },
  { n: 'العاصفة', peak: 1, ground: 'hard', tree: 'cedar', dense: .7, rain: 1, sun: .2, grip: 1, deep: '#2c3238', high: ['#2e3d4e', '#71879a', '#c2ccd0'], sky: ['#46586a', '#8b9da8', '#c8d0cc'], fog: [150, 164, 172], far: [[156, 170, 184], [70, 84, 102]], near: [[96, 120, 108], [42, 60, 62]], leaf: [[14, 40, 32], [80, 116, 70]], grass: [[44, 76, 34], [122, 156, 74]], under: '#40544c', soil: [[54, 54, 56], [122, 120, 114]], trail: [[92, 80, 64], [156, 140, 114]] },
  { n: 'القمم', peak: 1, ground: 'hard', dense: .5, snow: 1, clouds: .5, deep: '#3c4a62', high: ['#0a2a6e', '#3f7fd0', '#ffd9b8'], sky: ['#2a6cc0', '#8fc0ee', '#ffe6cc'], fog: [212, 226, 244], far: [[250, 252, 255], [120, 148, 200]], near: [[206, 222, 242], [78, 104, 148]], leaf: [[16, 58, 66], [206, 228, 236]], grass: [[150, 172, 188], [250, 253, 255]], under: '#8aa4c4', soil: [[74, 82, 98], [160, 168, 182]], trail: [[140, 142, 150], [214, 216, 222]] },
  { n: 'مغيب الجبل', peak: 1, ground: 'hard', tree: 'cedar', dense: .25, clouds: .8, deep: '#5a2c30', high: ['#2a2668', '#c25a8c', '#ffc27a'], sky: ['#4a4a9c', '#e88a7c', '#ffd28a'], fog: [240, 170, 130], far: [[248, 190, 160], [128, 74, 112]], near: [[206, 116, 92], [96, 50, 74]], leaf: [[40, 32, 40], [160, 104, 72]], grass: [[110, 74, 40], [226, 164, 90]], under: '#8a4c48', soil: [[112, 52, 44], [208, 124, 88]], trail: [[176, 100, 70], [250, 190, 130]] }];

// Track writer for the endless road and for the mountain. hard: 0..1.35, R: random source 0..1
window.PIECES = (hard, R, last = [], extra = 0) => { const n = (a, b) => Math.round(a + (b - a) * hard), P = [
  [0, 'hill', () => `coins ${n(8, 4)}|hill ${n(40, 100)} ${n(34, 28)}`], [0, 'whoops', () => `coins 6|whoops ${n(2, 4)} ${n(6, 14)}`], [0, 'jump', () => `jump ${n(42, 104)}`], [0, 'mud', () => `mud ${n(30, 54)} ${n(0, 3)}|flat 5`], [0, 'water', () => `water ${n(32, 46)} ${n(32, 54)}`],
  [.04, 'logs', () => `flat 6|logs ${n(2, 5)} ${n(16, 7)}`], [.06, 'rocks', () => `rocks ${n(22, 42)}`], [.08, 'bridge', () => 'bridge'], [.1, 'tyres', () => `loose ${R() < .5 ? 'tyre' : 'crate'} 6|flat 10`], [.14, 'climb', () => `to ${n(90, 230)} 34|drop ${n(60, 120)}|flat 14`],
  [.18, 'step', () => `step ${n(12, 27)}|flat 8`], [.22, 'gap', () => `gap ${n(40, 58)} ${n(130, 265)}|flat 6`], [.28, 'seesaw', () => 'seesaw|flat 16'], [.32, 'crumble', () => `crumble ${n(220, 480)}`], [.42, 'stones', () => `stones ${n(3, 7)} ${n(24, 36)}`], [.5, 'lift', () => `flat 8|lift ${n(320, 450)}|flat 8`], [.6, 'stairs', () => `step ${n(14, 26)}|flat 9|step ${n(14, 26)}|flat 9`],
  ...(extra ? [[.1, 'sand', () => `sand ${n(34, 60)} ${n(5, 14)}`], [.12, 'boost', () => `boost|hill ${n(50, 90)} 32`], [.2, 'spring', () => `spring ${n(100, 200)}|flat 6`], [.26, 'leap', () => `leap ${n(280, 370)}`], [.3, 'ice', () => `ice ${n(30, 44)} ${R() < .5 ? n(-40, -110) : 0}|flat 6`], [.34, 'drum', () => `drum ${n(2, 6)}|flat 6`], [.4, 'wind', () => `wind 54 ${n(5, 12)}`], [.45, 'tunnel', () => `tunnel ${n(40, 66)}`], [.5, 'fan', () => `fan ${n(280, 440)}`], [.55, 'hammer', () => `flat 12|hammer ${n(1, 3)}`], [.6, 'elevator', () => `elevator ${n(130, 230)}`]] : [])].filter(p => p[0] <= hard + .001 && !last.includes(p[1]));
  const p = P[R() * P.length | 0]; last.push(p[1]); if (last.length > 3) last.shift(); return p[2](); };
// The mountain: 8 parts of 10 camps. Six hard pieces in a row between camps, less help the higher you get.
window.MOUNTAIN = { parts: 8, camps: 10, level: k => { let q = 7919 * (k + 3); const R = () => (q = (q * 16807) % 2147483647) / 2147483647, last = [], out = []; for (let c = 0; c < 10; c++) { const hard = Math.min(1.35, .65 + .7 * (k * 10 + c) / 66); if (c) out.push('cp'); for (let i = 0; i < 6; i++) out.push(window.PIECES(hard, R, last)); if (R() < .7) out.push(`to ${60 + Math.round(R() * 90)} 26`); } return { n: 'جبل الوحش', w: [0, 1, 0, 1, 2, 2, 3, 3][k], help: Math.max(.05, .42 - k * .05), t: 0, seed: k + 1, mt: k, p: out.join('|') }; } };
