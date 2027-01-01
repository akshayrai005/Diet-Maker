import { Router } from 'express';
import { requireAuth } from '../../middleware/auth';
import type { Task } from './growth.types';
import { TALK_MORE } from './tasks.talk';
import { BODY_MORE } from './tasks.body';
import { WORK_MORE } from './tasks.work';
import { PEOPLE_MORE } from './tasks.people';
import { MIND_MORE } from './tasks.mind';
import { RESPECT_MORE } from './tasks.respect';
import { POLITICS_MORE } from './tasks.politics';
import { LESSONS_MORE } from './tasks.lessons';
import { SITUATIONS } from './situations';
import { TALK_100, BODY_100, WORK_100 } from './tasks.more100a';
import { PEOPLE_100, MIND_100, RESPECT_100 } from './tasks.more100b';

export const growthRouter = Router();
growthRouter.use(requireAuth as any);

const LABEL: Record<Task['category'], { emoji: string; name: string }> = {
  talk: { emoji: '🗣️', name: 'How to talk' },
  body: { emoji: '🚶', name: 'Body language' },
  work: { emoji: '💼', name: 'At work' },
  people: { emoji: '❤️', name: 'Girlfriend and family' },
  mind: { emoji: '🧠', name: 'Mind and emotions' },
  respect: { emoji: '🤝', name: 'Earning respect' },
};

/** Tasks are plain practice drills. Editing this list changes the app without a new release. */
const BASE_TASKS: Task[] = [
  // ---- talk ----
  { category: 'talk', title: 'Slow down by one beat', steps: ['In your next three conversations, pause for one second before you answer.', 'Speak about 20% slower than feels natural.'], minimum: 'Pause once before answering one person today.', why: 'Fast talking sounds nervous. A short pause makes you sound sure.' },
  { category: 'talk', title: 'Lower and calm your voice', steps: ['Before a call or meeting, breathe out slowly twice.', 'Start your first sentence in a lower, calm tone.'], minimum: 'Do two slow breaths before one call.', why: 'A steady, lower voice is taken more seriously than a loud or rushed one.' },
  { category: 'talk', title: 'Say "no" kindly', steps: ['When someone asks for something you cannot do, say: "I cannot do that today, but I can help in another way."', 'Offer one real alternative.'], minimum: 'Say "Let me check and get back to you" once instead of a quick yes.', why: 'A clear, kind no stops silent overload and keeps respect.' },
  { category: 'talk', title: 'Ask one good question', steps: ['In one conversation, ask "Could you say more about that?"', 'Listen to the whole answer without interrupting.'], minimum: 'Ask this question once, to anyone.', why: 'People feel respected when you ask and listen. They remember you for it.' },
  { category: 'talk', title: 'Repeat back to confirm', steps: ['When you get instructions, say: "Let me repeat that so I am sure I understood."', 'Give the short summary in your own words.'], minimum: 'Repeat back one instruction today.', why: 'It prevents mistakes and shows you are careful.' },
  { category: 'talk', title: 'Disagree without hurting', steps: ['Use: "I see it differently. Can I share my view?"', 'State your point once, with one reason, then stop.'], minimum: 'Use this sentence once, even on something small.', why: 'You keep your honesty, and people stay open to you.' },
  { category: 'talk', title: 'Message with warmth', steps: ['Before you send a work or family message, add one friendly line at the start.', 'Read it once as if you were the person receiving it.'], minimum: 'Add a friendly line to one message.', why: 'Short messages can sound cold. One warm line changes the tone.' },
  { category: 'talk', title: 'Talk about something other than work', steps: ['Start one small conversation about something non-work: food, a match, family.', 'Ask one follow-up question.'], minimum: 'Say a friendly hello with one extra sentence to someone.', why: 'Small talk builds trust, and trust is what gets people to back you.' },

  // ---- body language ----
  { category: 'body', title: 'Walk tall', steps: ['Walk for 5 minutes with your head up, shoulders back and chest open.', 'Look ahead, not at the ground or your phone.'], minimum: 'Walk tall from one door to the next.', why: 'Posture changes how others see you, and it helps your back and shoulders at the gym.' },
  { category: 'body', title: 'Steady walking pace', steps: ['Walk at an even, calm speed. Do not rush and do not drag.', 'Take full steps and let your arms swing naturally.'], minimum: 'Walk calmly for one minute.', why: 'A calm, steady walk looks confident. Rushing looks anxious.' },
  { category: 'body', title: 'Hold eye contact', steps: ['In each conversation, look at the person for about 3 to 5 seconds at a time.', 'Look away gently, then look back. Do not stare.'], minimum: 'Hold eye contact once while saying good morning.', why: 'Eye contact says "I am listening and I mean it."' },
  { category: 'body', title: 'Sit like you belong', steps: ['Sit with your back against the chair and your feet flat.', 'Keep your hands open on the table or your lap. Do not fold your arms.'], minimum: 'Fix your sitting position once in a meeting.', why: 'Open, steady posture shows calm and confidence.' },
  { category: 'body', title: 'Firm handshake and smile', steps: ['Greet one person with a firm, short handshake or a clear nod.', 'Smile with your eyes and say their name.'], minimum: 'Say one person\'s name when you greet them.', why: 'The first few seconds shape how people remember you.' },
  { category: 'body', title: 'Still hands, calm face', steps: ['While someone is talking, keep your hands still and your face relaxed.', 'Nod slowly to show you are following.'], minimum: 'Stay still and nod through one conversation.', why: 'Fidgeting shows nerves. Stillness shows you are in control.' },
  { category: 'body', title: 'Stand with space', steps: ['Stand with your feet about shoulder-width apart, weight even.', 'Do not lean on walls or cross your legs while talking.'], minimum: 'Stand properly for one conversation.', why: 'Taking a little space without being aggressive signals presence.' },
  { category: 'body', title: 'Good posture at your desk', steps: ['Set a reminder every hour: sit up, shoulders back, screen at eye level.', 'Stretch your chest for 20 seconds.'], minimum: 'Fix your posture at one reminder.', why: 'Slouching shrinks how you look and feel, and hurts your back.' },

  // ---- work ----
  { category: 'work', title: 'Trade a task, do not just absorb it', steps: ['When extra work arrives, say: "I can do this. To do it well I would move X. Which matters more?"', 'Let your manager choose.'], minimum: 'Ask "what should I move?" once.', why: 'It shows your workload and stops silent overload.' },
  { category: 'work', title: 'Speak once in a meeting', steps: ['Prepare one short point before the meeting.', 'Say it in the first 10 minutes, in two sentences.'], minimum: 'Say one sentence in one meeting, even just agreeing with a reason.', why: 'People notice those who contribute early and briefly.' },
  { category: 'work', title: 'Send a Friday update', steps: ['Write three lines: what you finished, what is in progress, what is blocked.', 'Send it to your manager.'], minimum: 'Write the three lines for yourself today.', why: 'Your work becomes visible without bragging.' },
  { category: 'work', title: 'Write down this week\'s win', steps: ['Note one result you delivered, with a number if possible.', 'Keep it in a "my results" list for your promotion talk.'], minimum: 'Write one sentence about something you finished.', why: 'Promotions go to those who can show evidence.' },
  { category: 'work', title: 'Ask for clarity on success', steps: ['For a new task, ask: "What would success look like for this?"', 'Write down the answer.'], minimum: 'Ask this once.', why: 'You work on the right thing, and you look like someone who owns results.' },
  { category: 'work', title: 'Thank one colleague, specifically', steps: ['Tell one person exactly what they did and how it helped you.', 'Do it in person or in a short message.'], minimum: 'Send a one-line thank you.', why: 'Specific thanks is remembered, and allies help you get noticed.' },
  { category: 'work', title: 'Ask a senior for advice', steps: ['Pick one senior person and ask: "Can I ask for your advice on this?"', 'Listen, then thank them.'], minimum: 'Decide whom you will ask tomorrow.', why: 'Asking for advice builds alliances with people who decide promotions.' },
  { category: 'work', title: 'Own your next step', steps: ['For one task, say the date you will finish it, and deliver on it.', 'If it slips, tell them before the deadline.'], minimum: 'Give a date for one small task and keep it.', why: 'Reliability is the quickest way to be taken seriously.' },

  // ---- girlfriend and family ----
  { category: 'people', title: 'Check: true, kind, useful', steps: ['Before you say something hard, ask: is it true, is it kind, is it useful?', 'Say it only if it passes, and in a calm voice.'], minimum: 'Do the check once before a hard sentence.', why: 'You keep your honesty and stop the hurt. This is your biggest lever at home.' },
  { category: 'people', title: 'Say it as "I feel"', steps: ['Turn one complaint into: "I feel ___ when ___. I would prefer ___."', 'Say it once, calmly.'], minimum: 'Use "I feel" once, about something small.', why: '"You always" starts a fight. "I feel" starts a conversation.' },
  { category: 'people', title: 'Listen without fixing', steps: ['Ask your girlfriend or a family member about their day.', 'Listen for 5 minutes. Say "that sounds hard" or "tell me more" instead of giving advice.'], minimum: 'Ask "how was your day?" and listen to the answer.', why: 'People often want to feel heard, not fixed.' },
  { category: 'people', title: 'One small kind act', steps: ['Do one small thing for her or your family, without being asked.', 'Tea, a message, a chore, a small surprise.'], minimum: 'Send one kind message.', why: 'Small, steady kindness outweighs rare big gestures.' },
  { category: 'people', title: 'Apologise cleanly', steps: ['If you were harsh, say: "I was too harsh. I am sorry. What I meant was..."', 'Do not add "but".'], minimum: 'Say sorry for one thing, with no excuse.', why: 'A quick, clean apology repairs trust fast.' },
  { category: 'people', title: 'Delay the reply when angry', steps: ['If you feel angry, wait ten minutes before you answer.', 'Walk or breathe slowly in the meantime, then reply.'], minimum: 'Wait one minute before replying once.', why: 'Anger makes you say things you cannot take back.' },
  { category: 'people', title: 'Plan one thing she enjoys', steps: ['Plan a small outing or activity your girlfriend likes, not what you like.', 'Tell her you planned it for her.'], minimum: 'Ask "what would you enjoy this weekend?"', why: 'Effort and attention show care more than words do.' },
  { category: 'people', title: 'Call or visit family', steps: ['Call one family member and ask about them, not only about plans.', 'Keep it to 10 minutes and end warmly.'], minimum: 'Send a "thinking of you" message.', why: 'Regular, warm contact keeps family close and happy.' },

  // ---- mind and emotions ----
  { category: 'mind', title: 'Two-minute slow breathing', steps: ['Breathe in for 4 seconds and out for 6 seconds, for 2 minutes.', 'Do it before a tense moment or at night.'], minimum: 'Take five slow breaths.', why: 'Slow breathing lowers stress in the short term and helps you stay calm.' },
  { category: 'mind', title: 'Name the feeling', steps: ['When you feel angry or low, say to yourself what it is: "I feel angry because..."', 'Then choose your response.'], minimum: 'Name one feeling in one word.', why: 'Naming a feeling calms it and stops it from driving what you say.' },
  { category: 'mind', title: 'Take criticism calmly', steps: ['If someone criticises you, say "Thank you, let me think about that" and nothing more.', 'Decide later what is useful.'], minimum: 'Pause before responding to one comment.', why: 'Staying calm under criticism builds respect.' },
  { category: 'mind', title: 'Ego check', steps: ['Notice one moment you wanted to be right more than to be helpful.', 'Choose "help" instead once today.'], minimum: 'Notice one moment and write it down.', why: 'Letting go of small wins gets you bigger ones.' },
  { category: 'mind', title: 'One focus block', steps: ['Put your phone away for 25 minutes and do one task only.', 'Take a 5-minute break after.'], minimum: 'Do 10 minutes of single-task focus.', why: 'Focus is a trainable skill, and it is how good work gets done.' },
  { category: 'mind', title: 'Reflect for three lines', steps: ['At night write: one thing I said well, one I would change, one I will say tomorrow.', 'Keep it short.'], minimum: 'Write one line.', why: 'Reviewing your day is how you improve faster.' },
  { category: 'mind', title: 'Learn one sentence of the Gita', steps: ['Read one verse aloud slowly, then say its meaning in your own words.', 'Use the idea once today.'], minimum: 'Read one line aloud.', why: 'Saying it from memory is a proven way to learn, and it trains your voice.' },
  { category: 'mind', title: 'Do the hard thing first', steps: ['Pick the task you are avoiding and work on it for 15 minutes first thing.', 'Then continue your day.'], minimum: 'Work on it for 5 minutes.', why: 'Doing hard things when you do not feel like it is the training for difficult times.' },
];

/** 73 tasks per area, 365 in all: a full year with no repeats. */
export const TASKS: Task[] = [...BASE_TASKS, ...TALK_MORE, ...BODY_MORE, ...WORK_MORE, ...PEOPLE_MORE, ...MIND_MORE, ...RESPECT_MORE, ...POLITICS_MORE, ...LESSONS_MORE, ...TALK_100, ...BODY_100, ...WORK_100, ...PEOPLE_100, ...MIND_100, ...RESPECT_100];

/** Day number in India time, so "today" changes at midnight IST. */
function epochDayIst(): number {
  return Math.floor((Date.now() + 5.5 * 3600_000) / 86_400_000);
}

/** Categories rotate each day; inside a category the tasks walk in order, so nothing repeats until the whole set is used. */
export function taskForDay(day: number): { cat: Task['category']; t: Task } {
  const cats = Object.keys(LABEL) as Task['category'][];
  const cat = cats[day % cats.length]!;
  const pool = TASKS.filter((t) => t.category === cat);
  const t = pool[Math.floor(day / cats.length) % pool.length]!;
  return { cat, t };
}

growthRouter.get('/growth/task', (_req, res) => {
  const day = epochDayIst();
  const { cat, t } = taskForDay(day);
  res.json({
    day,
    category: cat,
    categoryLabel: LABEL[cat].name,
    emoji: LABEL[cat].emoji,
    title: t.title,
    steps: t.steps,
    minimum: t.minimum,
    why: t.why,
    cycleDays: TASKS.length,
  });
});

/** One "how to react" situation a day (the formula and the exact words), plus the whole list for browsing. */
growthRouter.get('/growth/react', (_req, res) => {
  const day = epochDayIst();
  const index = day % SITUATIONS.length;
  res.json({ day, index, of: SITUATIONS.length, today: SITUATIONS[index], all: SITUATIONS });
});

/** Every way in one area, so the whole set can be browsed and not only today's pick. */
growthRouter.get('/growth/area/:cat', (req, res) => {
  const cat = String(req.params.cat) as Task['category'];
  if (!(cat in LABEL)) {
    res.status(400).json({ error: 'Unknown area.' });
    return;
  }
  const tasks = TASKS.filter((t) => t.category === cat).map((t) => ({ title: t.title, steps: t.steps, minimum: t.minimum, why: t.why }));
  res.json({ category: cat, label: LABEL[cat].name, emoji: LABEL[cat].emoji, count: tasks.length, tasks });
});
