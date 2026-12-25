const portraits = [
  ['#f6cfcb','#ba6743','#31202d','#ff7867',true],
  ['#c6dbff','#c27849','#352428','#3a6dc5',false],
  ['#f4d79d','#dc9667','#291c27','#a04579',true],
  ['#ddd2ff','#b86f45','#24202e','#7062c9',false],
  ['#b5e4d9','#c17d54','#432d2c','#169883',true],
  ['#cde0f3','#de9c6c','#222131','#263e71',false],
  ['#ffe0a6','#d8905f','#282033','#4f58bc',false],
]

export default function Avatar({ index = 6, name, size = 42 }) {
  if (index < 0) return <span className="avatar-initials" style={{ width: size, height: size }}>{name?.slice(0, 2).toUpperCase()}</span>
  const [bg, skin, hair, shirt, long] = portraits[index % portraits.length]
  return <svg aria-hidden="true" viewBox="0 0 80 80" width={size} height={size} className="shrink-0 rounded-full">
    <path fill={bg} d="M0 0h80v80H0z" />
    {long && <path fill={hair} d="M14 69Q20 55 17 32Q15 9 39 8Q63 7 63 35Q62 50 68 69Z"/>}
    <path d="M7 82Q8 60 36 58H44Q71 59 74 82" fill={shirt} />
    <path d="M32 46V60Q40 72 48 60V46Z" fill={skin}/>
    <path d="M32 49V56Q40 62 48 54V49" fill="#441628" opacity=".22"/>
    <g fill={skin}><ellipse cx="22" cy="38" rx="4" ry="5"/><ellipse cx="58" cy="38" rx="4" ry="5"/>
      <rect x="22" y="13" width="36" height="42" rx="17"/></g>
    <path d="M24 38V29Q34 28 42 18Q49 28 56 29L57 37Q65 12 43 10Q14 8 24 38" fill={hair}/>
    {!long && <path fill={hair} d={index === 3 ? 'M20 34C10 27 17 19 19 17Q17 7 28 9Q34 0 43 7Q51 3 54 10Q68 9 59 33L54 23 26 24Z' : 'M21 34Q14 22 24 15L21 9Q30 13 41 7Q61 2 60 23Q52 15 44 20Q33 27 26 23Z'}/>}
    {index === 4 && <circle cx="40" cy="8" r="11" fill={hair}/>}
    {index === 1 || index === 6 ? <path fill={hair} d="M23 38Q27 49 33 47L40 44L47 47Q55 48 57 38C56 63 24 63 23 38" opacity=".86"/> : null}
    <g stroke={hair} strokeWidth="2.2" strokeLinecap="round" fill="none">
      <path d="M29 32Q32 30 35 32M45 32Q49 30 51 32"/><path d="M32 36v2M48 36v2" strokeWidth="3" />
      <path d="M39 37L38 41H41" opacity=".34" strokeWidth="1.4" />
    </g>
    <path d="M34 45Q40 46 46 45Q40 53 34 45" fill="white"/>
    {long && <g fill="#ffe58c"><circle cx="20" cy="43" r="2.5"/><circle cx="60" cy="43" r="2.5"/></g>}
    {(index === 3 || index === 2) && <g stroke="#251f32" strokeWidth="1.8" fill="none"><circle cx="32" cy="37" r="6"/><circle cx="48" cy="37" r="6"/><path d="M38 36H42"/></g>}
    <path d="M27 61Q40 78 53 61" stroke="#fff" opacity=".45" strokeWidth="2.5" fill="none"/>
  </svg>
}
