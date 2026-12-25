-- Reserves money for one call, if the app still has enough left this month.
--
-- KEYS[1] = what this app has spent this month, for example budget-spent:<app id>:2026-12
-- ARGV[1] = the monthly budget
-- ARGV[2] = the most this call can cost
-- All amounts are whole micro-dollars: 1 dollar = 1,000,000
--
-- Returns 1 when the money is reserved, or 0 when there is not enough left.

local budget = tonumber(ARGV[1])
local highestCost = tonumber(ARGV[2])
local spent = tonumber(redis.call('GET', KEYS[1]) or '0')

if highestCost > 0 and spent + highestCost > budget then
  return 0
end

redis.call('INCRBY', KEYS[1], ARGV[2])
return 1
