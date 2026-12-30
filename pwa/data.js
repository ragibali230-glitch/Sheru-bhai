/* Structured game data for Sheru Bhai: Royal Empire (PWA) */
window.SHERU_DATA = {
  ranks: [
    { minRep: 0, title: 'Street King', lvlBase: 1 },
    { minRep: 200, title: 'City Boss', lvlBase: 5 },
    { minRep: 600, title: 'Royal Don', lvlBase: 12 },
    { minRep: 1400, title: 'Gold Emperor', lvlBase: 20 },
    { minRep: 2800, title: 'Supreme Lion King', lvlBase: 30 }
  ],

  shayari: [
    { hi: 'जंगल का राजा हो या शहर का… शेरू भाई के आगे सब झुकते हैं!', en: 'King of the jungle or the city — everyone bows before Sheru Bhai!' },
    { hi: 'सफ़ेद सूट, सुनहरी चेन… आज नीलामी भी हमारी और ताज भी हमारा!', en: 'White suit, golden chains — tonight the auction and the crown are ours!' },
    { hi: 'शेर कभी झपटता नहीं, वह सिर्फ़ एक दहाड़ में बाज़ी पलट देता है!', en: 'A lion never panics — one roar flips the entire game!' },
    { hi: 'चक्रव्यूह बड़ा हो या दुश्मन भारी… शेरू की एंट्री ही काफ़ी है!', en: 'No matter how big the trap or the rival — Sheru’s entry is enough!' },
    { hi: 'करोड़, अरब-खरब या ट्रिलियन… बोली हमेशा शेरू भाई के नाम पर रुकेगी!', en: 'Crores, Arab-Kharab or Trillions — the hammer always stops on Sheru Bhai!' },
    { hi: 'रफ़्तार इतनी रखो कि हवाएँ भी सलाम ठोकें!', en: 'Drive so bold that even the city winds salute you!' }
  ],

  vehicles: [
    { id: 'royal_suv', name: 'Black SUV (Thar-Style)', tag: 'Royal Icon', priceCr: 0, topSpeed: 215, armor: 85, image: './assets/sheru_suv.jpg' },
    { id: 'royal_sedan', name: 'SHERU 01 Sedan', tag: 'Luxury Fleet', priceCr: 0, topSpeed: 245, armor: 72, image: './assets/lobby.jpg' },
    { id: 'royal_superbike', name: 'Royal Superbike', tag: 'Street Blade', priceCr: 450, topSpeed: 310, armor: 48, image: './assets/sheru_walk.jpg' },
    { id: 'golden_beast', name: 'Golden Supercar', tag: 'Empire Edition', priceCr: 1200, topSpeed: 365, armor: 76, image: './assets/palace.jpg' },
    { id: 'armored_boss', name: 'Armored Boss Limo', tag: 'VIP Fortress', priceCr: 2200, topSpeed: 240, armor: 100, image: './assets/lobby.jpg' }
  ],

  auctionLots: [
    { id: 'lot_crown', name: 'Imperial White-Gold Crown', startCr: 200, rewardCr: 850, rewardDiamonds: 60, rep: 180, rivalMax: 1600 },
    { id: 'lot_penthouse', name: 'Skyline Golden Penthouse', startCr: 500, rewardCr: 1600, rewardDiamonds: 90, rep: 260, rivalMax: 3200 },
    { id: 'lot_yacht', name: 'Diamond Harbor Yacht', startCr: 800, rewardCr: 2400, rewardDiamonds: 120, rep: 340, rivalMax: 5000 },
    { id: 'lot_rolls', name: '24K Vintage Palace Cruiser', startCr: 400, rewardCr: 1250, rewardDiamonds: 75, rep: 220, rivalMax: 2400 },
    { id: 'lot_tower', name: 'Sheru Empire Central Tower', startCr: 1200, rewardCr: 4200, rewardDiamonds: 180, rep: 480, rivalMax: 8500 }
  ],

  missions: [
    { id: 'm1', chapter: 'Chapter 1: White Lion Rising', title: 'Rescue Your Son', mode: 'action', timeSec: 120, waves: 3, rewardCr: 650, rewardDiamonds: 45, rep: 150, desc: 'Clear Black Panther, Rival Guard, and Black Tiger waves outside the palace.' },
    { id: 'm2', chapter: 'Chapter 1: White Lion Rising', title: 'Reach the Auction Hall', mode: 'drive', timeSec: 75, waves: 1, rewardCr: 480, rewardDiamonds: 35, rep: 120, desc: 'Cruise in SHERU 01 with Nitro Boost to reach the golden hall in style.' },
    { id: 'm3', chapter: 'Chapter 2: The Grand Auction', title: 'Bid War vs Black Panther', mode: 'auction', timeSec: 60, waves: 1, rewardCr: 900, rewardDiamonds: 65, rep: 210, desc: 'Outbid Black Panther & Chhote Boss with +100 Cr, Arab-Kharab & Trillion bids!' },
    { id: 'm4', chapter: 'Chapter 2: The Grand Auction', title: 'Ambush at the Docks', mode: 'action', timeSec: 135, waves: 3, rewardCr: 850, rewardDiamonds: 55, rep: 190, desc: 'Defend the royal shipment with tactical Aim & Blast Grenades.' },
    { id: 'm5', chapter: 'Chapter 3: Crown Reclaimed', title: 'Golden Palace Showdown', mode: 'action', timeSec: 150, waves: 4, rewardCr: 1400, rewardDiamonds: 95, rep: 320, desc: 'Face elite Black Tiger squads in bright sunny downtown combat.' },
    { id: 'm6', chapter: 'Chapter 3: Crown Reclaimed', title: 'Royal Victory Parade', mode: 'drive', timeSec: 90, waves: 1, rewardCr: 750, rewardDiamonds: 50, rep: 170, desc: 'Show off your upgraded Supercar & hit every city checkpoint!' }
  ],

  leaderboardRivals: [
    { name: 'Black Panther', netWorthCr: 48500, rank: 'Shadow Syndicate' },
    { name: 'Chhote Boss', netWorthCr: 24200, rank: 'Harbor Baron' },
    { name: 'Golden Jackal', netWorthCr: 12800, rank: 'Auction Shark' },
    { name: 'Silver Cobra', netWorthCr: 6400, rank: 'Street Boss' },
    { name: 'Iron Tiger', netWorthCr: 3100, rank: 'Vault Guard' }
  ]
};
