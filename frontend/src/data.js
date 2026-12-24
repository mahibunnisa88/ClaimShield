import health from './images/health.jpg'
import health2 from './images/health2.jpg'
import life from './images/life.jpg'
import life2 from './images/life2.jpg'
import motor from './images/motor.jpg'
import motor2 from './images/motor2.jpg'
import home from './images/home.jpg'
import home2 from './images/home2.jpg'
import travel from './images/travel.jpg'
import travel2 from './images/travel2.jpg'
import business from './images/business.jpg'
import business2 from './images/business2.jpg'

/* `at` is the part of the photo to keep in view when it is cropped. */
export const CATEGORIES = [
  { id: 'health', name: 'Health', color: '#5BD6BE', soft: '#DDF6F0', img: health, at: '50% 18%', line: 'Hospital bills, day care and check-ups for you and your family.' },
  { id: 'life', name: 'Life', color: '#FFCB45', soft: '#FFF3D1', img: life, at: '70% 50%', line: 'Income for the people who depend on you, if you are not there.' },
  { id: 'motor', name: 'Motor', color: '#9CCFFF', soft: '#E2F1FF', img: motor, at: '50% 55%', line: 'Repairs, theft and third-party cover for your car or bike.' },
  { id: 'home', name: 'Home', color: '#FFA48F', soft: '#FFE9E3', img: home, at: '50% 50%', line: 'Your building and what is inside it, against fire, flood and theft.' },
  { id: 'travel', name: 'Travel', color: '#FFA3C4', soft: '#FFE6EF', img: travel, at: '50% 60%', line: 'Medical care, lost bags and cancelled trips while you are away.' },
  { id: 'business', name: 'Business', color: '#BDB8FF', soft: '#ECEAFF', img: business, at: '50% 50%', line: 'Stock, premises and liability cover for shops and small offices.' },
]
export const cat = (id) => CATEGORIES.find((c) => c.id === id) || CATEGORIES[0]

/* Photo and visible part for each plan. A plan without its own photo uses its category photo. */
const PHOTOS = {
  'family-health-secure': [health, '50% 18%'],
  'health-care-plus': [health2, '50% 25%'],
  'life-shield-term': [life, '70% 50%'],
  'future-income-life': [life2, '50% 32%'],
  'motor-shield': [motor, '50% 55%'],
  'motor-third-party': [motor2, '40% 60%'],
  'home-protect': [home, '50% 50%'],
  'home-contents': [home2, '50% 50%'],
  'travel-world': [travel, '50% 60%'],
  'travel-india': [travel2, '50% 50%'],
  'shop-secure': [business2, '50% 50%'],
  'office-complete': [business, '50% 50%'],
}

/* Plans come from the insurance_plans table when the site opens */
export let PLANS = []
export const setPlans = (list) => { PLANS = list.map((p) => { const c = cat(p.category), [img, at] = PHOTOS[p.id] || [c.img, c.at]; return { ...p, img, at } }) }
export const planById = (id) => PLANS.find((p) => p.id === id)

export const FAQS = [
  ['How do I file a claim?', 'Sign in, open Claims and choose File a claim. Pick the policy, enter the incident date and amount, and attach a PDF or JPG up to 2 MB.'],
  ['Who decides my claim?', 'One person reviews it and a different person gives the final decision. Claims above ₹50,000 always go to a claims manager.'],
  ['Why was my claim not accepted by the form?', 'A claim needs a policy that was active on the incident date, and the amount cannot be more than the cover you have left. The form tells you which rule stopped it.'],
  ['What happens to my cover after a claim is paid?', 'The settled amount is taken off your remaining cover for that policy term.'],
  ['Can I compare plans before I register?', 'Yes. Open Insurance plans and choose Compare on up to three plans.'],
]
