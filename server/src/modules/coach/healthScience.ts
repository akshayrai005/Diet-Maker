/**
 * Science-based health conditions module.
 * Every recommendation is grounded in biology — HOW foods interact with
 * the body at the cellular/organ level, not just "eat this / avoid that".
 *
 * References: hepatology research on NAFLD reversal, colorectal surgery
 * post-op guidelines, gastroenterology fiber mechanics, sports nutrition
 * protein synthesis research.
 */

// ─── CONDITION BIOLOGY ───────────────────────────────────────────────

export interface ConditionProfile {
  id: string;
  name: string;
  biology: string;
  keyMechanisms: string[];
  dietRules: DietRule[];
  supplementRules: SupplementRule[];
  exerciseNotes: string[];
  warnings: string[];
}

export interface DietRule {
  action: 'eat' | 'avoid' | 'limit';
  category: string;
  items: string[];
  reason: string;      // the biological WHY
  mechanism: string;   // how it works at cellular level
}

export interface SupplementRule {
  name: string;
  dose: string;
  timing: string;
  mechanism: string;
  caution?: string;
}

export const CONDITIONS: Record<string, ConditionProfile> = {

  fatty_liver: {
    id: 'fatty_liver',
    name: 'Non-Alcoholic Fatty Liver Disease (NAFLD)',
    biology: 'Excess triglycerides accumulate in hepatocytes (liver cells) when caloric intake exceeds the liver\'s ability to export fat as VLDL particles. Fructose is especially harmful — it bypasses glycolysis regulation and directly feeds de novo lipogenesis (fat creation) in the liver. Insulin resistance worsens the cycle: high insulin blocks fat export while promoting fat storage.',
    keyMechanisms: [
      'De novo lipogenesis: fructose/sugar → liver converts excess to fat directly',
      'Insulin resistance: high insulin traps fat in hepatocytes, blocks VLDL export',
      'Oxidative stress: accumulated fat generates reactive oxygen species (ROS), causing inflammation (NASH)',
      'Caloric deficit of 500-750 kcal/day → 7-10% weight loss reverses steatosis in most cases',
      'Exercise independently reduces intrahepatic fat even without weight loss via increased fatty acid oxidation',
    ],
    dietRules: [
      {
        action: 'avoid', category: 'Sugar & Fructose',
        items: ['added sugar', 'cold drinks', 'packaged juice', 'sweets', 'jaggery in excess', 'honey in excess'],
        reason: 'Fructose directly feeds liver fat creation',
        mechanism: 'Fructose enters hepatocytes via GLUT5, bypasses phosphofructokinase rate-limiting step, floods acetyl-CoA pool → triglyceride synthesis. Unlike glucose, fructose metabolism is NOT regulated by ATP levels.',
      },
      {
        action: 'avoid', category: 'Refined Carbs',
        items: ['maida', 'white bread', 'biscuits', 'naan', 'pizza base', 'instant noodles'],
        reason: 'Rapid glucose spike → insulin surge → fat storage in liver',
        mechanism: 'High glycemic index foods cause rapid blood glucose rise → pancreas releases excess insulin → insulin activates SREBP-1c transcription factor → upregulates lipogenic enzymes in liver.',
      },
      {
        action: 'avoid', category: 'Deep Fried & Trans Fats',
        items: ['pakora', 'samosa', 'puri', 'chips', 'namkeen', 'vanaspati ghee'],
        reason: 'Trans fats directly increase liver inflammation',
        mechanism: 'Trans fatty acids incorporate into hepatocyte membranes, increase TNF-α and IL-6 (inflammatory cytokines), activate NF-κB pathway → progression from simple steatosis to NASH.',
      },
      {
        action: 'eat', category: 'Omega-3 Rich Foods',
        items: ['flaxseeds (alsi)', 'walnuts', 'chia seeds', 'fatty fish (salmon, mackerel)'],
        reason: 'Omega-3 reduces liver fat and inflammation',
        mechanism: 'EPA/DHA activate PPARα receptor → increases hepatic fatty acid β-oxidation (fat burning). Also reduces SREBP-1c expression → less new fat creation. 2-4g/day shown to reduce liver fat by 30-50% in trials.',
      },
      {
        action: 'eat', category: 'High Fiber Foods',
        items: ['oats', 'millets', 'whole moong dal', 'vegetables', 'psyllium husk (isabgol)'],
        reason: 'Soluble fiber binds bile acids, forces liver to use cholesterol to make new bile',
        mechanism: 'Soluble fiber (beta-glucan in oats, mucilage in isabgol) binds bile acids in intestine → excreted in stool → liver pulls cholesterol from blood to synthesize replacement bile → net reduction in circulating and hepatic lipids.',
      },
      {
        action: 'eat', category: 'Cruciferous Vegetables',
        items: ['broccoli', 'cauliflower (gobhi)', 'cabbage (patta gobhi)', 'radish (mooli)'],
        reason: 'Contain sulforaphane which activates liver detox enzymes',
        mechanism: 'Sulforaphane and indole-3-carbinol activate Nrf2 pathway → upregulates Phase II detoxification enzymes (glutathione-S-transferase, UDP-glucuronosyltransferase) → helps liver process and clear accumulated toxins.',
      },
      {
        action: 'eat', category: 'Coffee & Green Tea',
        items: ['black coffee (unsweetened)', 'green tea'],
        reason: 'Caffeine and catechins directly reduce liver fat',
        mechanism: 'Caffeine inhibits TGF-β signaling → reduces hepatic stellate cell activation → prevents fibrosis. Chlorogenic acid in coffee activates AMPK → increases fatty acid oxidation. EGCG in green tea inhibits lipid absorption and activates hepatic autophagy.',
      },
      {
        action: 'limit', category: 'Saturated Fat',
        items: ['full-fat paneer', 'cream', 'butter', 'coconut oil', 'red meat'],
        reason: 'Excess saturated fat increases hepatic lipid accumulation',
        mechanism: 'Saturated fatty acids (palmitate) activate TLR4 receptor on Kupffer cells → triggers inflammatory cascade. Also directly incorporated into hepatocyte triglycerides. Use low-fat paneer/tofu, limit to 1 tsp ghee/meal.',
      },
    ],
    supplementRules: [
      { name: 'Vitamin E', dose: '400 IU/day', timing: 'With a meal containing fat', mechanism: 'Potent antioxidant that reduces hepatic oxidative stress and lobular inflammation. Only proven supplement for NASH in non-diabetic patients (PIVENS trial).', caution: 'Consult doctor if on blood thinners.' },
      { name: 'Omega-3 (flaxseed oil or fish oil)', dose: '2-4g EPA+DHA/day', timing: 'With meals', mechanism: 'Reduces hepatic de novo lipogenesis via PPARα activation and SREBP-1c suppression.' },
    ],
    exerciseNotes: [
      'Both aerobic and resistance training independently reduce intrahepatic fat',
      '150 min/week moderate aerobic exercise reduces liver fat by 20-30% even without weight loss',
      'Resistance training increases muscle mass → more glucose disposal sites → reduces insulin resistance → less fat driven into liver',
      'Post-exercise: muscle GLUT4 transporters stay active for 2-4 hours → glucose pulled from blood without needing insulin',
      'Walking 7000-8000 steps/day provides baseline fat oxidation throughout the day',
    ],
    warnings: [
      'Avoid unverified herbal "liver detox" mixes (Kalmegh, Kutki, Chirayata) — concentrated bitter herbs can stress an already fatty liver',
      'Alcohol is absolutely prohibited — even small amounts accelerate steatosis → NASH → fibrosis',
      'Rapid weight loss (>1.5 kg/week) can paradoxically WORSEN fatty liver by flooding it with mobilized fat',
    ],
  },

  constipation: {
    id: 'constipation',
    name: 'Chronic Constipation & Gas',
    biology: 'Constipation occurs when stool transit through the colon is too slow (>72 hours) or when the colon absorbs too much water from stool. High-protein diets (whey + eggs + soya) without adequate fiber and water compound this — protein digestion produces hydrogen sulfide and ammonia gases, and undigested protein ferments in the colon causing bloating.',
    keyMechanisms: [
      'Colonic transit time: fiber increases stool bulk → stretches colon wall → triggers mass peristaltic contractions',
      'Water balance: colon absorbs ~1.5L water/day from chyme → insufficient intake = dry hard stool',
      'Gut microbiome: fiber ferments to SCFAs (butyrate, propionate, acetate) → feeds colonocytes → stimulates mucus production → smoother passage',
      'High protein without fiber: protein putrefaction produces methane/H2S → bloating + slowed transit',
      'Gut-brain axis: stress/poor sleep → vagal tone drops → reduced peristalsis',
    ],
    dietRules: [
      {
        action: 'eat', category: 'Prebiotic Fiber',
        items: ['whole moong dal', 'masoor dal', 'oats', 'millets (unpolished)', 'flaxseeds'],
        reason: 'Feeds beneficial gut bacteria → produces butyrate',
        mechanism: 'Resistant starch and soluble fiber reach colon undigested → Bifidobacteria and Lactobacilli ferment them → produce butyrate (primary fuel for colonocytes) → colonocytes secrete more mucus → smoother stool passage + strengthened gut barrier.',
      },
      {
        action: 'eat', category: 'Probiotics',
        items: ['fresh homemade curd (dahi)', 'buttermilk (chaas)', 'kanji', 'fermented rice'],
        reason: 'Replenishes beneficial gut bacteria for gas reduction',
        mechanism: 'Live Lactobacillus and Bifidobacterium strains produce lactic acid → lowers colonic pH → inhibits gas-producing Clostridia species → reduces bloating. Also produce bacteriocins that suppress pathogenic bacteria.',
      },
      {
        action: 'eat', category: 'Anti-Gas Spices',
        items: ['jeera (cumin)', 'ajwain (carom seeds)', 'saunf (fennel)', 'hing (asafoetida)'],
        reason: 'Carminative — relaxes intestinal smooth muscle to release trapped gas',
        mechanism: 'Thymol (in ajwain) and anethole (in saunf) relax the lower esophageal sphincter and pyloric sphincter → allows gas to pass rather than accumulate. Hing inhibits growth of gas-producing bacteria in colon.',
      },
      {
        action: 'limit', category: 'Gas-Producing Foods (introduce slowly)',
        items: ['rajma', 'chole', 'raw cabbage', 'broccoli (raw)', 'cauliflower (raw)'],
        reason: 'Raffinose and stachyose sugars ferment rapidly → gas',
        mechanism: 'Humans lack alpha-galactosidase enzyme → cannot digest raffinose/stachyose oligosaccharides → reach colon intact → gut bacteria ferment them → CO2 + H2 + methane. Soaking overnight + pressure cooking well breaks down ~60% of these sugars. Introduce gradually to let microbiome adapt.',
      },
    ],
    supplementRules: [
      { name: 'Triphala', dose: '1 tsp powder in warm water', timing: 'Before bed', mechanism: 'Contains anthraquinone glycosides that stimulate Auerbach plexus (enteric nervous system) → increases peristaltic wave frequency. Also has prebiotic effect — feeds Bifidobacteria.', caution: 'Not for daily long-term use — bowel can become dependent. Use isabgol for daily maintenance.' },
    ],
    exerciseNotes: [
      'Walking 20+ min after meals increases gastric emptying rate by 50% and stimulates the gastrocolic reflex',
      'Deep diaphragmatic breathing massages the transverse colon → stimulates peristalsis',
      'Core exercises (planks, crunches) strengthen abdominal wall → more efficient intra-abdominal pressure during defecation without straining',
    ],
    warnings: [
      'Increasing fiber suddenly without water will WORSEN constipation — fiber needs water to form gel',
      'Whey protein + soya + eggs without matching fiber = guaranteed gas — always pair protein meals with vegetables',
      'Laxative dependency: avoid senna-based products (Isabgol Plus) beyond 5-7 days',
    ],
  },
};

// ─── FOOD SCIENCE DATABASE ─────────────────────────────────────────

export interface FoodScience {
  name: string;
  perHundredG: { kcal: number; protein: number; carb: number; fat: number; fiber: number };
  keyNutrients: string[];
  bodyEffect: string;
  bestFor: string[];
  cookingTip: string;
  pairWith: string[];
  avoidWith: string[];
}

export const STEAMED_FOODS: FoodScience[] = [
  {
    name: 'Boiled Eggs',
    perHundredG: { kcal: 155, protein: 13, carb: 1.1, fat: 11, fiber: 0 },
    keyNutrients: ['Complete amino acid profile', 'Choline (supports liver)', 'Vitamin D', 'B12', 'Selenium'],
    bodyEffect: 'Choline (147mg/egg) is essential for VLDL assembly — helps liver EXPORT fat. Leucine (1g/egg) triggers mTOR pathway for muscle protein synthesis.',
    bestFor: ['muscle building', 'fatty liver (choline exports fat)', 'morning protein'],
    cookingTip: 'Boil 10-12 min for hard-boiled. Protein bioavailability: boiled 91% vs raw 51%.',
    pairWith: ['whole wheat chapati', 'vegetables', 'black pepper (increases nutrient absorption)'],
    avoidWith: ['full-fat paneer in same meal (too much saturated fat for fatty liver)'],
  },
  {
    name: 'Palak (Spinach) - Steamed',
    perHundredG: { kcal: 23, protein: 2.9, carb: 3.6, fat: 0.4, fiber: 2.2 },
    keyNutrients: ['Non-heme iron (2.7mg)', 'Folate', 'Vitamin K', 'Nitrates', 'Thylakoids'],
    bodyEffect: 'Thylakoids (chloroplast membranes) slow fat digestion → increase satiety hormone CCK by 55% → you eat less. Nitrates convert to NO → vasodilation → better blood flow during exercise.',
    bestFor: ['weight loss (thylakoid satiety)', 'iron for energy', 'muscle pump during gym'],
    cookingTip: 'Steam only 2-3 min to preserve folate. Add lemon — Vitamin C converts non-heme iron (Fe3+) to absorbable form (Fe2+), increasing absorption 3-6x.',
    pairWith: ['lemon juice (iron absorption)', 'black pepper (piperine increases curcumin absorption if adding haldi)'],
    avoidWith: ['calcium-rich foods at same time (calcium blocks iron absorption at same transporter)'],
  },
  {
    name: 'Gajar (Carrot) - Boiled',
    perHundredG: { kcal: 41, protein: 0.9, carb: 9.6, fat: 0.2, fiber: 2.8 },
    keyNutrients: ['Beta-carotene (8285 μg)', 'Vitamin A precursor', 'Pectin fiber'],
    bodyEffect: 'Beta-carotene is fat-soluble — cooking + 1 tsp oil increases bioavailability by 6x vs raw. Body converts to retinol (Vitamin A) for immune function and cell repair. Pectin fiber feeds Bifidobacteria → butyrate production.',
    bestFor: ['gut health', 'immune function', 'eye health', 'skin repair'],
    cookingTip: 'Boiling increases beta-carotene availability. Always add small fat (olive oil/ghee) for absorption.',
    pairWith: ['olive oil or ghee (fat-soluble vitamin absorption)', 'other steamed vegetables'],
    avoidWith: [],
  },
  {
    name: 'Matar (Green Peas) - Boiled',
    perHundredG: { kcal: 81, protein: 5.4, carb: 14.5, fat: 0.4, fiber: 5.1 },
    keyNutrients: ['Plant protein', 'Vitamin K', 'Folate', 'Manganese', 'Thiamine'],
    bodyEffect: 'High fiber:carb ratio (5.1:14.5) means slow glucose release → low insulin spike → less fat driven to liver. Contains coumestrol (phytoestrogen) — anti-inflammatory.',
    bestFor: ['fiber boost', 'plant protein', 'blood sugar control'],
    cookingTip: 'Pressure cook or boil until soft. Frozen peas retain more nutrients than fresh peas stored >2 days.',
    pairWith: ['carrots', 'paneer/tofu (complete amino acid profile)'],
    avoidWith: [],
  },
  {
    name: 'Patta Gobhi (Cabbage) - Boiled',
    perHundredG: { kcal: 25, protein: 1.3, carb: 5.8, fat: 0.1, fiber: 2.5 },
    keyNutrients: ['Sulforaphane precursor', 'Vitamin C', 'Vitamin K', 'Glutamine'],
    bodyEffect: 'Glucosinolates → sulforaphane when chewed/cut → activates Nrf2 pathway in liver → Phase II detox enzyme upregulation. Glutamine feeds enterocytes (gut lining cells) → strengthens gut barrier.',
    bestFor: ['liver support', 'gut lining repair', 'weight loss (very low calorie)'],
    cookingTip: 'Boil well to reduce gas-causing raffinose. Add jeera/ajwain powder to further reduce gas.',
    pairWith: ['jeera powder (carminative)', 'other boiled vegetables'],
    avoidWith: ['eating raw in large quantities if prone to gas'],
  },
  {
    name: 'Khira (Cucumber) - Raw',
    perHundredG: { kcal: 15, protein: 0.7, carb: 3.6, fat: 0.1, fiber: 0.5 },
    keyNutrients: ['Water (95%)', 'Potassium', 'Silica', 'Fisetin (flavonoid)'],
    bodyEffect: 'Fisetin crosses blood-brain barrier → anti-inflammatory + neuroprotective. 95% water content hydrates stool from food side. Silica supports connective tissue repair.',
    bestFor: ['hydration', 'fissure-safe (soft, hydrating)', 'calorie dilution in meals'],
    cookingTip: 'Eat raw with skin for maximum fiber. Sprinkle rock salt + black pepper + lemon for taste without oil.',
    pairWith: ['tomato', 'lemon', 'as salad before meals (reduces total calorie intake by 12%)'],
    avoidWith: [],
  },
  {
    name: 'Tamatar (Tomato) - Raw',
    perHundredG: { kcal: 18, protein: 0.9, carb: 3.9, fat: 0.2, fiber: 1.2 },
    keyNutrients: ['Lycopene', 'Vitamin C', 'Potassium', 'Chromium'],
    bodyEffect: 'Lycopene is a potent antioxidant that specifically reduces hepatic oxidative stress. Chromium enhances insulin receptor sensitivity → better glucose uptake by muscles. Cooking INCREASES lycopene bioavailability 2-3x.',
    bestFor: ['fatty liver (lycopene reduces oxidative stress)', 'insulin sensitivity'],
    cookingTip: 'Raw in salad = more Vitamin C. Cooked = more lycopene. Both are good — alternate.',
    pairWith: ['olive oil (lycopene is fat-soluble)', 'cucumber in salad'],
    avoidWith: [],
  },
  {
    name: 'Lauki (Bottle Gourd) - Boiled',
    perHundredG: { kcal: 15, protein: 0.6, carb: 3.4, fat: 0.02, fiber: 0.5 },
    keyNutrients: ['Water (96%)', 'Zinc', 'Potassium', 'Choline'],
    bodyEffect: 'Ultra-low calorie density (15 kcal/100g) means you can eat 300g and consume only 45 kcal. 96% water content maximally hydrates stool. Choline supports liver fat export.',
    bestFor: ['weight loss', 'fissure-safe (maximum stool hydration)', 'fatty liver'],
    cookingTip: 'Steam or boil with just haldi, salt, jeera. The gentlest vegetable for post-surgery gut.',
    pairWith: ['moong dal (protein + fiber combo)', 'roti/millet'],
    avoidWith: [],
  },
  {
    name: 'Broccoli - Steamed',
    perHundredG: { kcal: 34, protein: 2.8, carb: 7, fat: 0.4, fiber: 2.6 },
    keyNutrients: ['Sulforaphane', 'Vitamin C', 'Vitamin K', 'Chromium', 'DIM (diindolylmethane)'],
    bodyEffect: 'Sulforaphane directly reduces hepatic lipid accumulation by 50% in studies. DIM modulates estrogen metabolism. Chromium potentiates insulin receptor → better muscle glucose uptake for gym recovery.',
    bestFor: ['fatty liver (#1 vegetable for liver fat reduction)', 'muscle recovery', 'anti-inflammatory'],
    cookingTip: 'Steam 3-5 min only — overcooking destroys myrosinase enzyme needed to convert glucoraphanin to sulforaphane. Chop and let sit 40 min before cooking to maximize sulforaphane.',
    pairWith: ['mustard powder (contains myrosinase — restores sulforaphane if overcooked)'],
    avoidWith: ['boiling in water (leaches 60% of sulforaphane into water)'],
  },
  {
    name: 'Sweet Potato (Shakarkandi) - Steamed',
    perHundredG: { kcal: 86, protein: 1.6, carb: 20, fat: 0.1, fiber: 3 },
    keyNutrients: ['Beta-carotene', 'Resistant starch (when cooled)', 'Manganese', 'Vitamin B6'],
    bodyEffect: 'When boiled and COOLED, starch retrogrades → becomes resistant starch (prebiotic) → feeds gut bacteria → butyrate production. GI drops from 94 (hot) to 72 (cooled). Manganese activates MnSOD (mitochondrial antioxidant).',
    bestFor: ['pre-workout clean carbs', 'gut health (cooled)', 'fatty liver safe carb'],
    cookingTip: 'Boil/steam, let cool 15 min before eating. Cooling converts ~12% of starch to resistant starch.',
    pairWith: ['post-workout with protein', 'cinnamon (improves insulin sensitivity)'],
    avoidWith: [],
  },
];

// ─── MILLET SCIENCE DATABASE ─────────────────────────────────────────

export interface MilletData {
  name: string;
  hindi: string;
  perHundredG: { kcal: number; protein: number; carb: number; fat: number; fiber: number; iron: number; calcium: number };
  glycemicIndex: number;
  bodyEffect: string;
  cookingNote: string;
  bestFor: string[];
}

export const MILLETS: MilletData[] = [
  {
    name: 'Browntop Millet', hindi: 'Hari Kangni / Korale',
    perHundredG: { kcal: 331, protein: 11.5, carb: 60, fat: 3.9, fiber: 12.5, iron: 0.6, calcium: 10 },
    glycemicIndex: 50,
    bodyEffect: 'Highest fiber among all millets. Rich in phenolic acids → strong antioxidant activity reduces hepatic oxidative stress.',
    cookingNote: 'Soak 6-8 hours. Cook with 3x water like rice. Can make upma, khichdi, or dosa batter.',
    bestFor: ['constipation (maximum fiber)', 'fatty liver', 'weight loss'],
  },
  {
    name: 'Barnyard Millet', hindi: 'Sanwa / Samo',
    perHundredG: { kcal: 307, protein: 6.2, carb: 65, fat: 2.2, fiber: 10.1, iron: 15.6, calcium: 11 },
    glycemicIndex: 50,
    bodyEffect: 'Lowest calorie density (307 kcal) and lowest GI (~50) among millets. Closest texture to soft white rice — easiest swap. Very high iron (15.6mg) for energy and hemoglobin.',
    cookingNote: 'Soak 6-8 hours. Cooks soft like rice with extra water. Best for khichdi or as rice replacement.',
    bestFor: ['rice replacement (similar texture)', 'iron deficiency', 'diabetes/fatty liver (lowest GI)'],
  },
  {
    name: 'Foxtail Millet', hindi: 'Kangni',
    perHundredG: { kcal: 331, protein: 12.3, carb: 60.9, fat: 4.3, fiber: 8, iron: 2.8, calcium: 31 },
    glycemicIndex: 52,
    bodyEffect: 'Highest protein among small millets (12.3g). Contains tryptophan → serotonin precursor → improves sleep quality. Good leucine content for muscle protein synthesis.',
    cookingNote: 'Soak 4-6 hours. Great for upma, pulao, or dosa. Slightly nutty flavor.',
    bestFor: ['muscle building (high protein)', 'better sleep', 'weight management'],
  },
  {
    name: 'Kodo Millet', hindi: 'Kodra / Varagu',
    perHundredG: { kcal: 309, protein: 8.3, carb: 65.6, fat: 1.4, fiber: 9, iron: 0.5, calcium: 27 },
    glycemicIndex: 55,
    bodyEffect: 'Lowest fat (1.4g) among millets — ideal for fatty liver. Rich in antioxidant polyphenols. Contains lecithin which strengthens nervous system.',
    cookingNote: 'Soak 6-8 hours. Best as rice replacement or in upma. Mild, neutral flavor.',
    bestFor: ['fatty liver (lowest fat)', 'antioxidant support', 'rice replacement'],
  },
  {
    name: 'Jowar (Sorghum)', hindi: 'Jowar',
    perHundredG: { kcal: 329, protein: 10.4, carb: 72.6, fat: 1.9, fiber: 10.2, iron: 4.1, calcium: 25 },
    glycemicIndex: 62,
    bodyEffect: 'Lightest and most versatile millet for daily roti/bhakri. Contains 3-deoxyanthocyanidins — unique antioxidants not found in other grains. Naturally gluten-free.',
    cookingNote: 'No soaking needed for flour. Make bhakri/roti directly. For whole grain: soak 6h and cook like rice.',
    bestFor: ['daily roti swap', 'easy transition from wheat', 'gut-friendly'],
  },
  {
    name: 'Bajra (Pearl Millet)', hindi: 'Bajra',
    perHundredG: { kcal: 361, protein: 11.6, carb: 67, fat: 5, fiber: 11.5, iron: 8, calcium: 42 },
    glycemicIndex: 54,
    bodyEffect: 'Highest iron (8mg) and calcium (42mg) among major millets. Thermogenic — produces body heat during digestion. High niacin content supports energy metabolism.',
    cookingNote: 'Best as bhakri/rotla in winter. Soak whole grain 8h for khichdi. Naturally heating — reduce in summer.',
    bestFor: ['winter staple', 'iron + calcium', 'energy metabolism'],
  },
  {
    name: 'Ragi (Finger Millet)', hindi: 'Nachni / Mandua',
    perHundredG: { kcal: 328, protein: 7.3, carb: 72, fat: 1.3, fiber: 3.6, iron: 3.9, calcium: 344 },
    glycemicIndex: 68,
    bodyEffect: 'Unmatched calcium (344mg/100g — 3x more than milk). Contains amino acid methionine absent in most cereals. Lower fiber than Siridhanya millets but best for bone density.',
    cookingNote: 'No soaking needed. Make porridge (ambli), roti, or dosa. Mixes well with other flours.',
    bestFor: ['bone density (highest calcium)', 'post-workout recovery mineral', 'gluten-free baking'],
  },
];

// ─── PROTEIN SOURCE SCIENCE ──────────────────────────────────────────

export interface ProteinSource {
  name: string;
  per100g: { kcal: number; protein: number; fat: number; fiber: number };
  aminoScore: number; // PDCAAS or DIAAS (1.0 = complete)
  absorption: string;
  muscleEffect: string;
  liverSafe: boolean;
  gutSafe: boolean;
  cookingMethod: string;
}

export const PROTEIN_SOURCES: ProteinSource[] = [
  {
    name: 'Boiled Eggs (whole)',
    per100g: { kcal: 155, protein: 13, fat: 11, fiber: 0 },
    aminoScore: 1.0,
    absorption: 'Highest bioavailability of any whole food (97% when cooked). Peak blood amino acids at 1.5-2 hours.',
    muscleEffect: 'Contains 1g leucine per egg — the threshold amino acid that triggers mTOR/p70S6K pathway for muscle protein synthesis (MPS). 3-4 eggs = leucine threshold (~2.5g) for maximum MPS.',
    liverSafe: true,
    gutSafe: true,
    cookingMethod: 'Hard boil 10-12 min. Soft boil 6-7 min. No oil needed.',
  },
  {
    name: 'Whey Protein Isolate',
    per100g: { kcal: 370, protein: 90, fat: 1, fiber: 0 },
    aminoScore: 1.0,
    absorption: 'Fastest protein absorption — peak blood amino acids in 60-90 min. "Fast protein" ideal post-workout.',
    muscleEffect: 'Highest leucine content of any protein (11g/100g). One 30g scoop = 3.3g leucine → maximally activates mTOR. Post-workout: muscle GLUT4 + amino acid transporters are upregulated for 2-4h → whey at this window maximizes MPS.',
    liverSafe: true,
    gutSafe: false, // can cause gas/bloating in some
    cookingMethod: 'Mix with cold water or milk AFTER workout (not during — can cause nausea mid-exercise). Avoid hot liquids — denatures protein structure (doesn\'t reduce amino acids but changes texture/taste).',
  },
  {
    name: 'Paneer (Low-fat)',
    per100g: { kcal: 265, protein: 18, fat: 20, fiber: 0 },
    aminoScore: 0.92,
    absorption: 'Contains casein — "slow protein" that forms clots in stomach → sustained amino acid release over 5-7 hours.',
    muscleEffect: 'Casein provides anti-catabolic effect — prevents muscle breakdown during sleep/long gaps between meals. Best at dinner or bedtime.',
    liverSafe: true, // low-fat version
    gutSafe: true,
    cookingMethod: 'Use LOW-FAT paneer or tofu for fatty liver. Can steam, grill, or add to boiled vegetables. Avoid deep-frying.',
  },
  {
    name: 'Tofu (Firm)',
    per100g: { kcal: 76, protein: 8, fat: 4.8, fiber: 0.3 },
    aminoScore: 0.91,
    absorption: 'Medium speed absorption. Soy protein shown to directly reduce hepatic lipid accumulation.',
    muscleEffect: 'Contains genistein isoflavone — does NOT lower testosterone in men at normal dietary intake (meta-analysis of 41 studies). Adequate for muscle building when combined with other protein sources.',
    liverSafe: true, // specifically beneficial
    gutSafe: true,
    cookingMethod: 'Press to remove water, then steam or pan-grill with minimal oil. Absorbs flavors well — add to boiled vegetables.',
  },
  {
    name: 'Soya Chunks (Textured Vegetable Protein)',
    per100g: { kcal: 345, protein: 52, fat: 0.5, fiber: 13 },
    aminoScore: 0.91,
    absorption: 'Medium. Rehydrated chunks = ~18g protein per 100g cooked weight. High fiber (13g) aids gut.',
    muscleEffect: 'Most protein-dense vegetarian source (52g/100g dry). Contains all essential amino acids. 50g dry soya chunks = 26g protein = nearly a full meal\'s protein needs.',
    liverSafe: true,
    gutSafe: true, // high fiber helps
    cookingMethod: 'Boil in water 10 min, squeeze out water, then add to curry or steamed vegetables. The boiling removes most of the beany taste and trypsin inhibitors.',
  },
  {
    name: 'Moong Dal (Boiled)',
    per100g: { kcal: 105, protein: 7.1, fat: 0.4, fiber: 1.5 },
    aminoScore: 0.76,
    absorption: 'Easiest-to-digest legume. Low in oligosaccharides → minimal gas compared to rajma/chole.',
    muscleEffect: 'Lower PDCAAS (0.76) — combine with grain (roti/millet) for complementary amino acids → together they reach ~0.95 score (lysine from dal + methionine from grain).',
    liverSafe: true,
    gutSafe: true, // the gentlest legume
    cookingMethod: 'Pressure cook 3-4 whistles. Season with haldi, salt, jeera tadka in minimal ghee.',
  },
  {
    name: 'Masoor Dal (Red Lentils - Boiled)',
    per100g: { kcal: 116, protein: 9, fat: 0.4, fiber: 1.8 },
    aminoScore: 0.78,
    absorption: 'Cooks fastest among dals (no soaking needed). Iron content (3.3mg/100g cooked) supports hemoglobin.',
    muscleEffect: 'Good supplementary protein source. Pair with roti/millet for complete amino acids. Higher iron than moong.',
    liverSafe: true,
    gutSafe: true,
    cookingMethod: 'Rinse and pressure cook 2-3 whistles. No soaking required. Mildest flavor of all dals.',
  },
];

// ─── DAILY PLAN ENHANCER ─────────────────────────────────────────────

export interface HealthEnhancedSchedule {
  bedtimeRoutine: ScheduleEnhancement[];
  morningRoutine: ScheduleEnhancement[];
  mealModifiers: MealModifier[];
  hydrationPlan: HydrationBlock[];
  dailySupplements: SupplementReminder[];
}

export interface ScheduleEnhancement {
  time: string;
  action: string;
  detail: string;
  science: string;
}

export interface MealModifier {
  mealSlot: string;
  additions: string[];
  removals: string[];
  reason: string;
}

export interface HydrationBlock {
  time: string;
  amount: string;
  type: string;
  reason: string;
}

export interface SupplementReminder {
  time: string;
  name: string;
  dose: string;
  withFood: boolean;
  mechanism: string;
}

export function generateHealthEnhancements(conditions: string[]): HealthEnhancedSchedule {
  const hasFattyLiver = conditions.includes('fatty_liver');
  const hasConstipation = conditions.includes('constipation');

  const bedtime: ScheduleEnhancement[] = [];
  const morning: ScheduleEnhancement[] = [];
  const mealMods: MealModifier[] = [];
  const hydration: HydrationBlock[] = [];
  const supplements: SupplementReminder[] = [];

  // ── Bedtime routine ──
  if (hasConstipation) {
    bedtime.push({
      time: '21:30',
      action: 'Isabgol in warm water/milk',
      detail: '1 tsp isabgol in 200ml warm water or toned milk. Drink immediately (gels in 1-2 min). Chase with 1 glass plain water. Wait 20-30 min before lying down.',
      science: 'Psyllium mucilage absorbs 10-20x its weight in water → gel coats stool → softens overnight → easy morning passage. 2-hour gap from any medicines required.',
    });
  }
  if (hasFattyLiver) {
    bedtime.push({
      time: '22:00',
      action: 'Haldi milk (optional)',
      detail: '1/4 tsp haldi in warm toned milk. No sugar/jaggery.',
      science: 'Curcumin activates AMPK pathway → increases hepatic fat oxidation. Piperine (black pepper) increases curcumin bioavailability by 2000%. Add a tiny pinch of black pepper.',
    });
  }

  // ── Morning routine ──
  morning.push({
    time: '06:00',
    action: 'Warm water + soaked almonds',
    detail: '500ml warm water on empty stomach. 4-5 overnight soaked almonds (peel removed).',
    science: 'Warm water stimulates gastrocolic reflex → triggers mass peristaltic movement in colon → morning bowel movement. Soaked almonds: soaking removes phytic acid (which blocks mineral absorption) and tannins (which inhibit protein digestion).',
  });
  if (hasFattyLiver) {
    morning.push({
      time: '06:15',
      action: 'Black coffee or green tea',
      detail: '1 cup unsweetened black coffee or green tea.',
      science: 'Caffeine inhibits TGF-β → reduces liver fibrosis. Chlorogenic acid activates AMPK → increases fatty acid oxidation in hepatocytes by 30%. 2-3 cups/day associated with 40% reduced risk of NASH progression.',
    });
  }

  // ── Meal modifiers ──
  mealMods.push({
    mealSlot: 'breakfast',
    additions: ['1 tsp ground flaxseed on eggs/oats'],
    removals: [],
    reason: 'Flaxseed: 2.3g ALA omega-3 per tbsp → converts to EPA (5-10%) → reduces hepatic inflammation. Lignans are phytoestrogens that reduce liver fat independently.',
  });
  mealMods.push({
    mealSlot: 'lunch',
    additions: ['Raw salad (khira + tamatar) BEFORE the meal', '1 tsp olive oil drizzled on vegetables'],
    removals: ['white rice (replace with millet)'],
    reason: 'Starting with raw salad: volume pre-loading reduces total meal calorie intake by 12% (Penn State study). Olive oil oleic acid stimulates bile → natural intestinal lubricant for fissure safety.',
  });
  mealMods.push({
    mealSlot: 'dinner',
    additions: ['Boiled vegetables (lauki/tori/palak/gajar/matar/gobhi)', 'Lemon + rock salt + black pepper only'],
    removals: ['heavy masala', 'red chili', 'deep-fried items'],
    reason: 'Light steamed dinner: fast gastric emptying → less acid reflux at night. Bland seasoning: no capsaicin to irritate healed fissure tissue during next morning bowel movement.',
  });

  // ── Hydration plan ──
  const waterBlocks: HydrationBlock[] = [
    { time: '06:00', amount: '500ml', type: 'warm water', reason: 'Triggers gastrocolic reflex for morning bowel movement' },
    { time: '08:30', amount: '300ml', type: 'plain water', reason: 'Post-breakfast hydration for isabgol fiber activation' },
    { time: '10:30', amount: '300ml', type: 'plain water', reason: 'Mid-morning — keeps stool hydrated in colon' },
    { time: '12:00', amount: '300ml', type: 'plain water', reason: 'Pre-lunch — volume pre-loading reduces calorie intake' },
    { time: '14:30', amount: '300ml', type: 'plain water', reason: 'Post-lunch — aids digestion of protein' },
    { time: '16:30', amount: '300ml', type: 'plain water or buttermilk', reason: 'Pre-gym hydration — dehydrated muscles lose 10-15% strength' },
    { time: '18:30', amount: '500ml', type: 'water during/after gym', reason: 'Replace sweat losses — 1% dehydration = 5% performance drop' },
    { time: '20:30', amount: '200ml', type: 'plain water', reason: 'Post-dinner — but reduce before bed to avoid sleep disruption' },
  ];
  hydration.push(...waterBlocks);

  // ── Supplements ──
  if (hasConstipation) {
    supplements.push({
      time: '21:30', name: 'Isabgol (Psyllium Husk)', dose: '1-2 tsp (5-10g)',
      withFood: false,
      mechanism: 'Absorbs 10-20x water weight → forms viscous gel → softens stool → passes without straining',
    });
  }
  supplements.push({
    time: '08:00', name: 'Ground Flaxseed (Alsi)', dose: '1 tsp',
    withFood: true,
    mechanism: 'ALA omega-3 → EPA conversion → reduces hepatic inflammation. Lignans reduce liver fat.',
  });

  return {
    bedtimeRoutine: bedtime,
    morningRoutine: morning,
    mealModifiers: mealMods,
    hydrationPlan: hydration,
    dailySupplements: supplements,
  };
}

// ─── FOOD CHECKER SCIENCE ────────────────────────────────────────────

export interface FoodCheckResult {
  food: string;
  verdict: 'eat' | 'moderate' | 'avoid';
  science: string;
  bodyEffect: string;
  bestTime: string;
  pairWith: string[];
  conditionNotes: { condition: string; note: string; mechanism: string }[];
}

export function checkFoodScience(foodName: string, conditions: string[]): FoodCheckResult | null {
  const n = foodName.toLowerCase();

  // Check steamed foods
  for (const f of STEAMED_FOODS) {
    if (n.includes(f.name.toLowerCase().split(' ')[0]!.toLowerCase()) ||
        f.name.toLowerCase().includes(n)) {
      const notes: FoodCheckResult['conditionNotes'] = [];
      if (conditions.includes('fatty_liver')) {
        const liverRule = CONDITIONS.fatty_liver!.dietRules.find(r =>
          r.items.some(i => i.toLowerCase().includes(n) || n.includes(i.toLowerCase().split(' ')[0]!)));
        if (liverRule) notes.push({ condition: 'Fatty Liver', note: liverRule.reason, mechanism: liverRule.mechanism });
      }
      return {
        food: f.name,
        verdict: 'eat',
        science: f.bodyEffect,
        bodyEffect: f.bodyEffect,
        bestTime: f.bestFor.join(', '),
        pairWith: f.pairWith,
        conditionNotes: notes,
      };
    }
  }

  // Check millets
  for (const m of MILLETS) {
    if (n.includes(m.name.toLowerCase().split(' ')[0]!) || n.includes(m.hindi.toLowerCase().split(' ')[0]!)) {
      return {
        food: `${m.name} (${m.hindi})`,
        verdict: 'eat',
        science: m.bodyEffect,
        bodyEffect: `Per 100g: ${m.perHundredG.kcal} kcal, ${m.perHundredG.protein}g protein, ${m.perHundredG.fiber}g fiber, GI: ${m.glycemicIndex}. ${m.bodyEffect}`,
        bestTime: m.bestFor.join(', '),
        pairWith: ['dal (complementary amino acids)', 'vegetables', 'curd'],
        conditionNotes: [
          { condition: 'Fatty Liver', note: 'Low GI → low insulin spike → less hepatic lipogenesis', mechanism: `GI ${m.glycemicIndex} vs white rice 73 → ${Math.round((1 - m.glycemicIndex / 73) * 100)}% less insulin response` },
          { condition: 'Constipation', note: `${m.perHundredG.fiber}g fiber/100g — ${m.perHundredG.fiber > 10 ? 'excellent' : 'good'} for stool bulk`, mechanism: 'Insoluble fiber increases stool mass → stretches colon wall → triggers peristalsis' },
        ],
      };
    }
  }

  // Check protein sources
  for (const p of PROTEIN_SOURCES) {
    if (n.includes(p.name.toLowerCase().split(' ')[0]!) || p.name.toLowerCase().includes(n)) {
      return {
        food: p.name,
        verdict: p.liverSafe && p.gutSafe ? 'eat' : 'moderate',
        science: p.muscleEffect,
        bodyEffect: `Per 100g: ${p.per100g.kcal} kcal, ${p.per100g.protein}g protein. Amino score: ${p.aminoScore}. ${p.absorption}`,
        bestTime: p.cookingMethod,
        pairWith: [],
        conditionNotes: [
          { condition: 'Muscle Building', note: p.muscleEffect, mechanism: p.absorption },
          ...(!p.liverSafe ? [{ condition: 'Fatty Liver', note: 'Use with caution — high saturated fat', mechanism: 'Saturated fatty acids activate TLR4 → hepatic inflammation' }] : []),
          ...(!p.gutSafe ? [{ condition: 'Gut', note: 'May cause gas/bloating — take with water, not milk if sensitive', mechanism: 'Lactose or whey protein fermentation in colon → gas production' }] : []),
        ],
      };
    }
  }

  return null;
}
