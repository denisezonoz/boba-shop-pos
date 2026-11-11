// Kitchen Display recipes (SCRUM-94): how to make each menu drink in the standard 24 oz cup,
// plus the logic that applies an order's customizations (sweetness, ice, extra toppings).
//
// To add or change a recipe, edit RECIPES below. Recipes are matched by the drink's menu
// name (case-insensitive), so renaming a drink in the Manager Dashboard means renaming its
// entry here too. A drink with no entry still gets standard steps built from the ingredients
// linked to it on the menu, marked as not yet written.
//
// Each recipe:
//   method  'shaken'  - mix in a shaker with ice, pour into the cup
//           'layered' - build in the cup over ice (fresh milk drinks)
//           'blended' - blend with ice
//   prep    steps done first, before building the drink (optional)
//   cup     what goes into the bottom of the empty cup (optional)
//   base    what goes into the shaker or blender, or is poured over the ice for 'layered'
//   top     what goes on top after pouring (optional)
//   note    a tip shown under the steps (optional)
// Sweetness, ice, and the customer's extra toppings are added automatically; don't list them.

const RECIPES = {
  // ---- Milk Tea ----
  'Classic Pearl Milk Tea': {
    method: 'shaken',
    cup: ['Pearls, 1 scoop (2 oz)'],
    base: ['Black tea, 8 oz', 'Non-dairy creamer, 2 scoops'],
  },
  'Honey Pearl Milk Tea': {
    method: 'shaken',
    cup: ['Pearls, 1 scoop (2 oz)'],
    base: ['Black tea, 8 oz', 'Non-dairy creamer, 2 scoops', 'Honey, 1 oz'],
    note: 'Honey is part of the recipe; the sweetness level only changes the sugar syrup.',
  },
  'Coffee Creama': {
    method: 'shaken',
    base: ['Black tea, 6 oz', 'Coffee, 2 oz', 'Non-dairy creamer, 2 scoops'],
    top: ['Crema, 2 oz, spooned gently over the top so it floats'],
  },
  'Coffee Milk Tea w/ Coffee Jelly': {
    method: 'shaken',
    cup: ['Coffee jelly, 1 scoop (2 oz)'],
    base: ['Black tea, 6 oz', 'Coffee, 2 oz', 'Non-dairy creamer, 2 scoops'],
  },
  'Hokkaido Pearl Milk Tea': {
    method: 'shaken',
    cup: ['Pearls, 1 scoop (2 oz)'],
    base: ['Black tea, 8 oz', 'Non-dairy creamer, 2 scoops', 'Hokkaido syrup, 1 oz'],
  },
  'Taro Pearl Milk Tea': {
    method: 'shaken',
    prep: ['Whisk taro powder, 3 tbsp, with 2 oz hot water until smooth with no lumps.'],
    cup: ['Pearls, 1 scoop (2 oz)'],
    base: ['Taro mixture (from step 1)', 'Whole milk, 6 oz'],
  },
  'Mango Green Milk Tea': {
    method: 'shaken',
    base: ['Green tea, 8 oz', 'Non-dairy creamer, 2 scoops', 'Mango puree, 1.5 oz'],
  },
  'Golden Retriever': {
    method: 'shaken',
    cup: ['Pudding, 1 scoop (2 oz)'],
    base: ['Thai tea, 6 oz', 'Whole milk, 2 oz', 'Condensed milk, 1 oz', 'Hokkaido syrup, 0.5 oz'],
    note: 'Condensed milk is part of the recipe; the sweetness level only changes the sugar syrup.',
  },
  'Coconut Pearl Milk Tea': {
    method: 'shaken',
    cup: ['Pearls, 1 scoop (2 oz)'],
    base: ['Black tea, 7 oz', 'Coconut milk, 2 oz', 'Non-dairy creamer, 1 scoop'],
  },

  // ---- Fruit Tea ----
  'Mango Green Tea': {
    method: 'shaken',
    base: ['Green tea, 10 oz', 'Mango puree, 2 oz'],
  },
  'Passion Chess': {
    method: 'shaken',
    cup: [
      'Lychee jelly, 1/2 scoop (1 oz)',
      'Crystal boba, 1/2 scoop (1 oz)',
      'Mango popping boba, 1/2 scoop (1 oz)',
    ],
    base: ['Green tea, 10 oz', 'Passion fruit puree, 1.5 oz'],
  },
  'Berry Lychee Burst': {
    method: 'shaken',
    cup: ['Strawberry popping boba, 1 scoop (2 oz)'],
    base: ['Green tea, 10 oz', 'Strawberry puree, 1.5 oz', 'Lychee syrup, 1 oz'],
  },
  'Honey Lemonade': {
    method: 'shaken',
    cup: ['Honey jelly, 1 scoop (2 oz)'],
    base: ['Cold water, 10 oz', 'Lemon juice, 2 oz', 'Honey, 1 oz'],
    note: 'Honey is part of the recipe; the sweetness level only changes the sugar syrup.',
  },
  'Strawberry Banana Blast': {
    method: 'blended',
    base: ['Strawberry puree, 2 oz', 'Banana, 1/2 fresh, peeled', 'Whole milk, 4 oz'],
    top: ['Strawberry puree, a thin drizzle'],
  },

  // ---- Matcha Tea ----
  'Matcha Pearl Milk Tea': {
    method: 'shaken',
    prep: ['Whisk matcha powder, 2 tsp, with 2 oz hot water until smooth and frothy.'],
    cup: ['Pearls, 1 scoop (2 oz)'],
    base: ['Matcha (from step 1)', 'Cold water, 6 oz', 'Non-dairy creamer, 2 scoops'],
  },
  'Matcha Fresh Milk': {
    method: 'layered',
    prep: ['Whisk matcha powder, 2 tsp, with 2 oz hot water until smooth and frothy.'],
    base: ['Whole milk, 8 oz'],
    top: ['Matcha (from step 1), poured slowly over the back of a spoon so it floats'],
  },
  'Strawberry Matcha Fresh Milk': {
    method: 'layered',
    prep: ['Whisk matcha powder, 2 tsp, with 2 oz hot water until smooth and frothy.'],
    cup: ['Strawberry puree, 1.5 oz'],
    base: ['Whole milk, 7 oz'],
    top: ['Matcha (from step 1), poured slowly over the back of a spoon so it floats'],
  },
  'Mango Matcha Fresh Milk': {
    method: 'layered',
    prep: ['Whisk matcha powder, 2 tsp, with 2 oz hot water until smooth and frothy.'],
    cup: ['Mango puree, 1.5 oz'],
    base: ['Whole milk, 7 oz'],
    top: ['Matcha (from step 1), poured slowly over the back of a spoon so it floats'],
  },
  'Matcha Ice Blended': {
    method: 'blended',
    base: ['Whole milk, 6 oz', 'Matcha powder, 2 tsp'],
  },

  // ---- Blended ----
  'Oreo w/ Pearl': {
    method: 'blended',
    cup: ['Pearls, 1 scoop (2 oz)'],
    base: ['Whole milk, 6 oz', 'Oreo crumbs, 3 tbsp'],
    top: ['Oreo crumbs, 1 tsp sprinkled on top'],
  },
  'Taro w/ Pudding': {
    method: 'blended',
    cup: ['Pudding, 1 scoop (2 oz)'],
    base: ['Whole milk, 6 oz', 'Taro powder, 3 tbsp'],
  },
  'Thai Tea w/ Pearl': {
    method: 'blended',
    cup: ['Pearls, 1 scoop (2 oz)'],
    base: ['Thai tea, 6 oz', 'Condensed milk, 1 oz'],
    note: 'Condensed milk is part of the recipe; the sweetness level only changes the sugar syrup.',
  },
  'Coffee w/ Ice Cream': {
    method: 'blended',
    base: ['Coffee, 3 oz', 'Whole milk, 4 oz', 'Ice cream, 1 scoop'],
  },
  'Mango w/ Ice Cream': {
    method: 'blended',
    base: ['Mango puree, 2 oz', 'Ice cream, 1 scoop', 'Cold water, 3 oz'],
  },
  'Strawberry w/ Lychee Jelly & Ice Cream': {
    method: 'blended',
    cup: ['Lychee jelly, 1 scoop (2 oz)'],
    base: ['Strawberry puree, 2 oz', 'Ice cream, 1 scoop', 'Cold water, 3 oz'],
  },
  'Peach Tea w/ Lychee Jelly': {
    method: 'blended',
    cup: ['Lychee jelly, 1 scoop (2 oz)'],
    base: ['Oolong tea, 6 oz', 'Peach syrup, 1.5 oz'],
  },
  'Lava Flow': {
    method: 'blended',
    cup: ['Strawberry puree, 1.5 oz, swirled up the inside walls of the cup'],
    base: ['Pineapple puree, 2 oz', 'Thai tea, 4 oz', 'Whole milk, 3 oz', 'Hokkaido syrup, 0.5 oz'],
    note: 'Pour slowly down the middle so the strawberry swirl stays visible.',
  },

  // ---- Seasonal ----
  'Pumpkin Spice Milk Tea': {
    method: 'shaken',
    base: ['Black tea, 8 oz', 'Whole milk, 2 oz', 'Pumpkin spice syrup, 1 oz'],
    top: ['Cinnamon, a light dusting'],
  },
  'Midnight Poison Tea': {
    method: 'shaken',
    base: ['Black tea, 8 oz', 'Blackberry syrup, 1.5 oz', 'Honey, 0.5 oz'],
    top: ['Oreo crumbs, 1 tbsp sprinkled on top'],
    note: 'Honey is part of the recipe; the sweetness level only changes the sugar syrup.',
  },
  'Pumpkin Spice Matcha': {
    method: 'layered',
    prep: ['Whisk matcha powder, 2 tsp, with 2 oz hot water until smooth and frothy.'],
    base: ['Whole milk, 7 oz, stirred with pumpkin spice syrup, 1 oz'],
    top: ['Matcha (from step 1), poured slowly over the back of a spoon so it floats'],
  },
  'Peppermint Mocha Milk Tea': {
    method: 'shaken',
    base: ['Black tea, 6 oz', 'Coffee, 2 oz', 'Whole milk, 2 oz', 'Mocha sauce, 1 oz', 'Peppermint syrup, 0.5 oz'],
  },
};

const KitchenRecipes = (() => {
  // Sugar syrup per sweetness level for a 24 oz drink.
  const SUGAR_SYRUP = { 30: '0.5 oz', 50: '0.75 oz', 80: '1.25 oz', 100: '1.5 oz' };

  // Extra toppings that go on top of the drink. Every other topping (boba, popping boba,
  // jellies, pudding, ice cream) goes into the bottom of the cup first, before the drink.
  const TOP_TOPPINGS = new Set(['Crema']);
  const TOPPING_PORTIONS = {
    'Ice Cream': '1 scoop',
    Crema: '2 oz, spooned gently over the top',
  };

  // Linked ingredients that aren't part of making the drink itself.
  const PACKAGING = new Set(['Cup', 'Sealing Film', 'Boba Straw', 'Napkin', 'Ice', 'Sugar Syrup']);
  const TOPPING_WORDS = /pearl|jelly|boba|pudding|ice cream/i;

  const byName = new Map(Object.entries(RECIPES).map(([name, recipe]) => [name.trim().toLowerCase(), recipe]));

  function sugarSyrup(percent) {
    if (SUGAR_SYRUP[percent]) return SUGAR_SYRUP[percent];
    // Any other level: scale 1.5 oz for 100%, to the nearest quarter ounce.
    return `${Math.round((1.5 * percent) / 100 * 4) / 4} oz`;
  }

  function toppingPortion(name) {
    return TOPPING_PORTIONS[name] || '1 scoop (2 oz)';
  }

  // A drink with no written recipe: standard steps from its linked menu ingredients.
  function fallbackRecipe(item) {
    const ingredients = (item.ingredients || []).filter((name) => !PACKAGING.has(name));
    const recipe = {
      method: item.category === 'Blended' ? 'blended' : 'shaken',
      cup: [],
      base: [],
      top: [],
      generated: true,
    };
    for (const name of ingredients) {
      if (TOP_TOPPINGS.has(name)) recipe.top.push(`${name}, ${toppingPortion(name)}`);
      else if (TOPPING_WORDS.test(name)) recipe.cup.push(`${name}, ${toppingPortion(name)}`);
      else recipe.base.push(`${name}, standard portion`);
    }
    if (recipe.base.length === 0) recipe.base.push('Drink base, standard portion');
    return recipe;
  }

  // One step: text, optional sub-lines, and whether it comes from this order's customizations
  // (the Kitchen Display highlights those).
  function step(text, { lines = [], custom = false } = {}) {
    return { text, lines, custom };
  }

  // Builds the exact steps for one drink on a ticket, with its sweetness, ice, and extra toppings.
  function build(item) {
    const recipe = byName.get(String(item.drink).trim().toLowerCase()) || fallbackRecipe(item);
    const steps = [];
    const extrasBottom = item.toppings.filter((name) => !TOP_TOPPINGS.has(name));
    const extrasTop = item.toppings.filter((name) => TOP_TOPPINGS.has(name));
    const ice = item.ice;
    const syrup = item.sweetness > 0 ? sugarSyrup(item.sweetness) : null;
    const sweetText = (where) => (syrup
      ? `Sweetness ${item.sweetness}%: add sugar syrup, ${syrup}, ${where}.`
      : 'Sweetness 0%: no sugar syrup.');
    // The liquid used to top off a No Ice drink (and sweetened for layered drinks): the first
    // base entry that is a plain liquid, skipping prepared mixtures like "Matcha (from step 1)".
    const liquid = recipe.base.find((entry) => /tea|milk|coffee|water|juice/i.test(entry) && !/from step/i.test(entry))
      || recipe.base[0];
    const firstBase = liquid ? liquid.split(',')[0].toLowerCase() : 'drink base';

    for (const text of recipe.prep || []) steps.push(step(text));

    if (recipe.cup && recipe.cup.length > 0) {
      steps.push(step('Add to the bottom of the cup:', { lines: recipe.cup }));
    }
    if (extrasBottom.length > 0) {
      steps.push(step('Extra toppings (customer added), into the bottom of the cup:', {
        lines: extrasBottom.map((name) => `${name}, ${toppingPortion(name)}`),
        custom: true,
      }));
    }

    if (recipe.method === 'layered') {
      steps.push(ice === 'No Ice'
        ? step('No Ice: leave the ice out of the cup.', { custom: true })
        : step(`${ice} ice: fill the cup ${ice === 'Less' ? 'halfway' : 'to the top'} with ice.`, { custom: true }));
      steps.push(step(sweetText(`stirred into the ${firstBase}`), { custom: true }));
      steps.push(step(`Pour into the cup${ice === 'No Ice' ? '' : ' over the ice'}:`, { lines: recipe.base }));
      if (ice === 'No Ice') {
        steps.push(step(`No Ice: top off with extra ${firstBase} so the cup is full.`, { custom: true }));
      }
    } else if (recipe.method === 'blended') {
      steps.push(step('Add to the blender:', { lines: recipe.base }));
      steps.push(step(sweetText('to the blender'), { custom: true }));
      steps.push(ice === 'No Ice'
        ? step(`No Ice: blend without ice; add 2 oz extra ${firstBase} for volume (it will be thinner).`, { custom: true })
        : step(`${ice} ice: add ${ice === 'Less' ? '1 cup' : '1.5 cups'} of ice to the blender.`, { custom: true }));
      steps.push(step('Blend on high for 30 to 40 seconds until smooth, then pour into the cup.'));
    } else {
      steps.push(step('Add to the shaker:', { lines: recipe.base }));
      steps.push(step(sweetText('to the shaker'), { custom: true }));
      if (ice === 'No Ice') {
        steps.push(step('No Ice: no ice in the shaker.', { custom: true }));
        steps.push(step(`Shake for 5 seconds, pour into the cup, and top off with extra ${firstBase} so the cup is full.`, { custom: true }));
      } else {
        steps.push(step(`${ice} ice: add ${ice === 'Less' ? 'a half scoop of ice (about 4 oz)' : 'a full scoop of ice (about 8 oz)'} to the shaker.`, { custom: true }));
        steps.push(step('Cap and shake hard for 10 seconds, then pour everything into the cup.'));
      }
    }

    if (recipe.top && recipe.top.length > 0) {
      steps.push(step('Top with:', { lines: recipe.top }));
    }
    if (extrasTop.length > 0) {
      steps.push(step('Extra toppings (customer added), on top:', {
        lines: extrasTop.map((name) => `${name}, ${toppingPortion(name)}`),
        custom: true,
      }));
    }

    steps.push(step('Seal the cup, add a boba straw, and set it out with a napkin.'));

    return {
      steps,
      note: recipe.note || '',
      generated: Boolean(recipe.generated),
    };
  }

  return { build };
})();
